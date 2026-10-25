package api.base;

import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.responses.LoginResponse;
import config.Config;
import io.restassured.response.Response;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for API tests that call endpoints protected by a token: logs in as the admin or as
 * the customer test account, with credentials from {@link Config}.
 *
 * <p>The token lives 300 s, so it is never cached: every call logs in again.
 */
public abstract class BaseAuthApiTest extends BaseApiTest {

  /**
   * Logs in as the admin.
   *
   * @return access token of the admin test account
   */
  protected String adminToken() {
    return login(Config.adminEmail(), Config.adminPassword());
  }

  /**
   * Logs in as the customer.
   *
   * @return access token of the customer test account
   */
  protected String customerToken() {
    return login(Config.customerEmail(), Config.customerPassword());
  }

  private String login(String email, String password) {
    Response response = new UsersClient(SPEC).login(new LoginRequest(email, password));
    assertThat(response.statusCode()).as("precondition: log in as " + email).isEqualTo(200);
    return response.as(LoginResponse.class).accessToken();
  }
}
