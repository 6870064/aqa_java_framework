package api;

import api.client.RegisterUserClient;
import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.responses.LoginResponse;
import config.Config;
import api.model.requests.UserRequest;
import api.model.responses.UserResponse;
import helpers.UserRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class RegisterUserTest extends BaseApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(RegisterUserTest.class);

  /**
   * Id of the user this test created, or {@code null} if it created none. JUnit makes a new
   * instance of the class per test, so the field is private to one test and safe for parallel runs.
   */
  private String createdUserId;

  /**
   * Deletes the user the finished test created (only an admin may do it). Cleanup problems are
   * logged, not thrown: they must not turn a passed test into a failed one.
   */
  @AfterEach
  void deleteCreatedUser() {
    if (createdUserId == null) {
      return;
    }
    try {
      UsersClient client = new UsersClient(SPEC);
      String adminToken = client.login(new LoginRequest(Config.adminEmail(), Config.adminPassword()))
          .as(LoginResponse.class).accessToken();
      int status = client.delete(createdUserId, adminToken).statusCode();
      if (status != 204) {
        LOG.warn("Cleanup: DELETE /users/{} returned {}", createdUserId, status);
      }
    } catch (RuntimeException e) {
      LOG.warn("Cleanup: could not delete user {}", createdUserId, e);
    }
  }

  /**
   * A new user with valid data is registered; the response echoes the submitted data and adds the
   * generated id and creation time, but never the password.
   */
  @Test
  @DisplayName("POST /users/register returns 201 and the created user")
  @Description("""
      1. Build a valid user request with a random name, date of birth and unique email.
      2. Send POST /users/register.
      3. Verify the response status is 201.
      4. Verify the body: first_name, last_name, phone, dob, email and address equal the request.
      5. Verify 'id' and 'created_at' are generated (non-blank).
      6. Verify the body contains no 'password' field.
      """)
  void registerNewUserTest() {
    UserRequest userRequest = UserRequestFactory.valid();
    Response response = new RegisterUserClient(SPEC).register(userRequest);

    assertThat(response.statusCode()).isEqualTo(201);
    createdUserId = response.jsonPath().getString("id");
    UserResponse user = response.as(UserResponse.class);
    assertThat(user.firstName()).isEqualTo(userRequest.firstName());
    assertThat(user.lastName()).isEqualTo(userRequest.lastName());
    assertThat(user.phone()).isEqualTo(userRequest.phone());
    assertThat(user.dob()).isEqualTo(userRequest.dob());
    assertThat(user.email()).isEqualTo(userRequest.email());
    assertThat(user.address()).isEqualTo(userRequest.address());
    assertThat(user.id()).isNotBlank();
    assertThat(user.createdAt()).isNotBlank();
    assertThat(response.jsonPath().getMap("$")).doesNotContainKey("password");
  }

  /**
   * Invalid registration data is rejected with 422, and the error body names exactly the
   * offending field.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param request    valid user with one field made invalid
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidRegistrations")
  @DisplayName("POST /users/register returns 422 for invalid data")
  @Description("""
      1. Take a valid user request and make one field invalid (the case under test).
      2. Send POST /users/register.
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      """)
  void registerWithInvalidDataReturns422(String caseName, UserRequest request, String errorField) {
    Response response = new RegisterUserClient(SPEC).register(request);

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("$")).containsOnlyKeys(errorField);
    assertThat(response.jsonPath().getList(errorField)).isNotEmpty();
  }

  static Stream<Arguments> invalidRegistrations() {
    UserRequest valid = UserRequestFactory.valid();
    return Stream.of(
        Arguments.of("first_name is null", valid.withFirstName(null), "first_name"),
        Arguments.of("first_name is empty", valid.withFirstName(""), "first_name"),
        Arguments.of("last_name is null", valid.withLastName(null), "last_name"),
        Arguments.of("email is null", valid.withEmail(null), "email"),
        Arguments.of("email is empty", valid.withEmail(""), "email"),
        Arguments.of("password is null", valid.withPassword(null), "password"),
        Arguments.of("password is empty", valid.withPassword(""), "password"),
        Arguments.of("password is shorter than 8 characters", valid.withPassword("Aa1!"), "password"),
        Arguments.of("password has no digit", valid.withPassword("Strong!Pass"), "password"),
        Arguments.of("password has no symbol", valid.withPassword("Str0ngPass1"), "password"),
        Arguments.of("password has no upper case letter", valid.withPassword("str0ng!pass1"), "password"),
        Arguments.of("dob is null", valid.withDob(null), "dob"),
        Arguments.of("customer is younger than 18", valid.withDob(LocalDate.now().minusYears(10).toString()), "dob"),
        Arguments.of("customer is older than 75", valid.withDob(LocalDate.now().minusYears(100).toString()), "dob"));
  }

  /**
   * Registering a second user with an email that is already taken is rejected with 409.
   */
  @Test
  @DisplayName("POST /users/register returns 409 for a duplicate email")
  @Description("""
      1. Register a valid user; verify the response status is 201.
      2. Register another valid user that has the same email.
      3. Verify the response status is 409.
      4. Verify the first message of the 'email' error says the email already exists.
      """)
  void registerDuplicateEmailReturns409() {
    RegisterUserClient client = new RegisterUserClient(SPEC);
    UserRequest first = UserRequestFactory.valid();
    Response firstResponse = client.register(first);
    assertThat(firstResponse.statusCode()).isEqualTo(201);
    createdUserId = firstResponse.jsonPath().getString("id");

    Response response = client.register(UserRequestFactory.valid().withEmail(first.email()));

    assertThat(response.statusCode()).isEqualTo(409);
    assertThat(response.jsonPath().getString("email[0]")).contains("already exists");
  }
}
