package api.users;

import api.base.BaseAuthApiTest;
import api.client.RegisterUserClient;
import api.client.UsersClient;
import api.model.requests.ForgotPassword;
import api.model.requests.LoginRequest;
import api.model.requests.UserRequest;
import helpers.UserRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

public class ForgotPasswordTest extends BaseAuthApiTest {

  private final UsersClient users = new UsersClient(SPEC);
    private String createdUserId;


  @AfterEach
  void deleteCreatedUser() {
    if(createdUserId == null) {
      return;
    }

    try {
      int status = users.delete(createdUserId, adminToken()).statusCode();
      if (status != 204) {
        LOG.warn("Cleanup: DELETE /users/{} returned {}", createdUserId, status);
      }
    } catch (RuntimeException | AssertionError e) {
      LOG.warn("Cleanup: could not delete user {}", createdUserId, e);
    }
  }


  /**
   * A registered user asks for a password reset without being logged in: the API confirms it, the
   * original password stops working, and the account accepts the reset password ({@code welcome02})
   * instead.
   */
  @Test
  @DisplayName("POST /users/forgot-password returns 200 and replaces the password")
  @Description("""
      1. Register a valid user; verify the response status is 201.
      2. Send POST /users/forgot-password with the user's email and no token.
      3. Verify the response status is 200 and 'success' is true.
      4. Log in with the original password; verify the response status is 401 and the 'error' is 'Unauthorized'.
      5. Log in with the reset password 'welcome02'; verify the response status is 200.
      """)
  void forgotPasswordTest() {
    UserRequest userRequest = UserRequestFactory.valid();
    Response response = new RegisterUserClient(SPEC).register(userRequest);

    assertThat(response.statusCode()).isEqualTo(201);
    createdUserId = response.jsonPath().getString("id");

    UsersClient usersClient = new UsersClient(SPEC);

    ForgotPassword forgotPassword = new ForgotPassword(userRequest.email());
    Response forgotPasswordResponse = usersClient.forgotPassword(forgotPassword);

    assertThat(forgotPasswordResponse.statusCode()).isEqualTo(200);
    assertThat(forgotPasswordResponse.jsonPath().getBoolean("success")).isTrue();

    LoginRequest loginRequest = new LoginRequest(userRequest.email(), userRequest.password());
    Response loginResponse = usersClient.login(loginRequest);

    assertThat(loginResponse.statusCode()).isEqualTo(401);
    assertThat(loginResponse.jsonPath().getString("error")).isEqualTo("Unauthorized");

    LoginRequest secondLoginRequest = new LoginRequest(userRequest.email(), "welcome02");
    Response thirdLoginResponse = usersClient.login(secondLoginRequest);
    assertThat(thirdLoginResponse.statusCode()).isEqualTo(200);
  }
}