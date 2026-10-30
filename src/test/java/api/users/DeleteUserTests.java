package api.users;

import api.base.BaseAuthApiTest;
import api.client.RegisterUserClient;
import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.requests.UserRequest;
import api.model.responses.LoginResponse;
import config.Config;
import helpers.UserRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

public class DeleteUserTests extends BaseAuthApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(DeleteUserTests.class);
  private final UsersClient users = new UsersClient(SPEC);

  /**
   * Id of a user this test registered and has not deleted yet, or {@code null}. The test clears it
   * once the API has deleted the user, so the cleanup touches only users that are still there.
   * JUnit makes a new instance of the class per test, so the field is private to one test and safe
   * for parallel runs.
   */
  private String createdUserId;

  /**
   * Deletes the user the test registered if the test failed before deleting it. Cleanup problems
   * are logged, not thrown: they must not turn a passed test into a failed one.
   */
  @AfterEach
  void deleteCreatedUser() {
    if (createdUserId == null) {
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
   * An admin deletes a user: the API answers 204, and the user is gone for good: it can no longer
   * be read by id, and its credentials no longer work.
   */
  @Test
  @DisplayName("DELETE /users/{id} returns 204 and deletes the user")
  @Description("""
      1. Register a new user and log in with its credentials; verify the login succeeds (200).
      2. Log in as the admin.
      3. Send DELETE /users/{id} for the registered user with the admin token.
      4. Verify the response status is 204.
      5. Request GET /users/{id} with the admin token and verify the status is 404.
      6. Log in again with the credentials of the deleted user and verify the status is 401.
      """)
  void adminDeletesUserTest() {
    UserRequest userRequest = UserRequestFactory.valid();
    Response response = new RegisterUserClient(SPEC).register(userRequest);
    LoginRequest loginRequest = new LoginRequest(
        userRequest.email(),
        userRequest.password());

    assertThat(response.statusCode()).isEqualTo(201);
    createdUserId = response.jsonPath().getString("id");

    UsersClient client = new UsersClient(SPEC);
    String adminToken = client.login(new LoginRequest(Config.adminEmail(), Config.adminPassword()))
        .as(LoginResponse.class).accessToken();
    Response deleteResponse = client.delete(createdUserId, adminToken);
    assertThat(deleteResponse.statusCode()).as("delete user").isEqualTo(204);

    Response getResponse = client.get(createdUserId, adminToken);
    assertThat(getResponse.statusCode()).as("get deleted user").isEqualTo(404);

    Response loginResponse = client.login(loginRequest);
    assertThat(loginResponse.statusCode()).as("login as deleted user").isEqualTo(401);
    assertThat(loginResponse.jsonPath().getString("error")).isEqualTo("Unauthorized");
  }

  /**
   * A user cannot delete the own account: only an admin may delete users, so the API answers 403
   * and the user stays, its credentials still work.
   */
  @Test
  @DisplayName("DELETE /users/{id} returns 403 when a user deletes the own account")
  @Description("""
      1. Register a new user and log in with its credentials to get the user's own token.
      2. Send DELETE /users/{id} for this user with the user's own token.
      3. Verify the response status is 403 and the message is "Forbidden".
      4. Log in again with the same credentials and verify the status is 200: the user was not deleted.
      """)
  void userDeletesHimselfTest() {
    UserRequest userRequest = UserRequestFactory.valid();
    Response response = new RegisterUserClient(SPEC).register(userRequest);
    LoginRequest loginRequest = new LoginRequest(
        userRequest.email(),
        userRequest.password());

    assertThat(response.statusCode()).isEqualTo(201);
    createdUserId = response.jsonPath().getString("id");

    UsersClient client = new UsersClient(SPEC);
    String userToken = client.login(new LoginRequest(userRequest.email(), userRequest.password()))
        .as(LoginResponse.class).accessToken();
    Response deleteResponse = client.delete(createdUserId, userToken);
    assertThat(deleteResponse.statusCode()).as("delete user by himself").isEqualTo(403);

    assertThat(deleteResponse.jsonPath().getString("message")).isEqualTo("Forbidden");
    Response loginResponse = client.login(loginRequest);
    assertThat(loginResponse.getStatusCode()).as("login user").isEqualTo(200);
  }
}
