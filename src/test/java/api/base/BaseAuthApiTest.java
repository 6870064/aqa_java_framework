package api.base;

/**
 * Base class for API tests that call endpoints protected by a token: gives the admin and the
 * customer token of the test accounts, see {@link AuthTokens}.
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
    return AuthTokens.admin();
  }

  /**
   * Logs in as the customer.
   *
   * @return access token of the customer test account
   */
  protected String customerToken() {
    return AuthTokens.customer();
  }
}
