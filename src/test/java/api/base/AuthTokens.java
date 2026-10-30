package api.base;

import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.responses.LoginResponse;
import config.Config;
import io.restassured.response.Response;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Logs in as the admin or as the customer test account, with credentials from {@link Config}, and
 * returns the access token.
 *
 * <p>The methods are static, so any test can use them, not only the API tests that extend
 * {@link BaseAuthApiTest}: a UI test, for example, needs a token to check the result of a UI
 * scenario through the API.
 *
 * <p>The token lives 300 s, so it is never cached: every call logs in again. Ask for the token
 * right before it is used.
 */
public final class AuthTokens {

  private AuthTokens() {
  }

  /**
   * Logs in as the admin.
   *
   * @return access token of the admin test account
   */
  public static String admin() {
    return login(Config.adminEmail(), Config.adminPassword());
  }

  /**
   * Logs in as the customer.
   *
   * @return access token of the customer test account
   */
  public static String customer() {
    return login(Config.customerEmail(), Config.customerPassword());
  }

  /**
   * Logs in as the given user, e.g. a customer the test has registered itself.
   *
   * @param email    email of the user
   * @param password password of the user
   * @return access token of the user
   */
  public static String of(String email, String password) {
    return login(email, password);
  }

  private static String login(String email, String password) {
    Response response = new UsersClient(BaseApiTest.SPEC).login(new LoginRequest(email, password));
    assertThat(response.statusCode()).as("precondition: log in as " + email).isEqualTo(200);
    return response.as(LoginResponse.class).accessToken();
  }
}
