package api.users;

import api.base.BaseApiTest;
import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.responses.LoginResponse;
import config.Config;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tags.Smoke;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * API tests for user authentication ({@code POST /users/login}).
 */
public class UserAuthApiTest extends BaseApiTest {

  /**
   * A registered customer logs in with valid credentials and receives a bearer access token.
   */
  @Test
  @Smoke
  @DisplayName("POST /users/login returns 200 and a bearer access token")
  @Description("""
      1. Build a login request with the customer test account (credentials come from Config).
      2. Send POST /users/login.
      3. Verify the response status is 200.
      4. Verify the body: non-blank 'access_token', 'token_type' is 'bearer', 'expires_in' is present.
      """)
  void loginReturnsAccessTokenTest() {
    Response response = new UsersClient(SPEC).login(new LoginRequest(
        Config.customerEmail(),
        Config.customerPassword()));

    assertThat(response.statusCode()).isEqualTo(200);
    LoginResponse login = response.as(LoginResponse.class);
    assertAll(
        () -> assertThat(login.accessToken()).isNotBlank(),
        () -> assertThat(login.tokenType()).isEqualTo("bearer"),
        () -> assertThat(login.expiresIn()).isNotNull());
  }


  /**
   * Credentials of an unknown account are rejected with 401 and an error message, and no token is
   * issued.
   */
  @Test
  @DisplayName("POST /users/login returns 401 for unknown credentials")
  @Description("""
      1. Build a login request with an email that has no account and an arbitrary password.
      2. Send POST /users/login.
      3. Verify the response status is 401.
      4. Verify the body field 'error' is 'Unauthorized'.
      """)
  void loginWithInvalidCredentialsTest() {
    Response response = new UsersClient(SPEC).login(new LoginRequest(
        "invalid_email@example.com", "qwerty123"));

    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.jsonPath().getString("error")).isEqualTo("Unauthorized");
  }
}
