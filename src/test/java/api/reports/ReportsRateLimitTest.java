package api.reports;

import api.base.BaseApiTest;
import api.client.RegisterUserClient;
import api.client.ReportsClient;
import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.requests.UserRequest;
import api.model.responses.LoginResponse;
import config.Config;
import helpers.UserRequestFactory;
import io.qameta.allure.Description;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test of the rate limit of the {@code /reports} endpoints: 60 requests per minute per user.
 *
 * <p>The limit is per user, so the test registers its own customer and spends only that
 * customer's quota; the admin and customer accounts that {@link ReportsTest} uses stay untouched.
 * The limit is checked before the role, so the customer's 403 answers count as well.
 */
public class ReportsRateLimitTest extends BaseApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(ReportsRateLimitTest.class);

  private static final int LIMIT_PER_MINUTE = 60;

  /** Specification without the logging and Allure filters, for the 60 uninteresting requests. */
  private static final RequestSpecification QUIET_SPEC = new RequestSpecBuilder()
      .setBaseUri(Config.apiUrl())
      .setContentType(ContentType.JSON)
      .setAccept(ContentType.JSON)
      .build();

  /**
   * Id of the user this test registered, or {@code null} before the registration. JUnit makes a
   * new instance of the class per test, so the field is private to one test.
   */
  private String createdUserId;

  /**
   * Deletes the registered user (only an admin may do it). Cleanup problems are logged, not
   * thrown: they must not turn a passed test into a failed one.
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
   * The 61st report request within a minute is refused with 429.
   */
  @Test
  @DisplayName("GET /reports/* returns 429 after 60 requests per minute of one user")
  @Description("""
      1. Register a new customer and log in with it.
      2. Request GET /reports/customers-by-country 60 times in a row with its token.
      3. Verify none of the 60 responses is 429 (a customer gets 403, but is counted).
      4. Request the same report a 61st time.
      5. Verify the response status is 429 and the message is "Too many requests".
      """)
  void reportsAreRateLimitedTest() {
    UserRequest user = UserRequestFactory.valid();
    Response registration = new RegisterUserClient(SPEC).register(user);
    assertThat(registration.statusCode()).as("precondition: register a customer").isEqualTo(201);
    createdUserId = registration.jsonPath().getString("id");
    Response login = new UsersClient(SPEC).login(new LoginRequest(user.email(), user.password()));
    assertThat(login.statusCode()).as("precondition: log in").isEqualTo(200);
    String token = login.as(LoginResponse.class).accessToken();

    ReportsClient quietReports = new ReportsClient(QUIET_SPEC);
    List<Integer> statuses = new ArrayList<>();
    for (int i = 0; i < LIMIT_PER_MINUTE; i++) {
      statuses.add(quietReports.customersByCountry(token).statusCode());
    }
    Response response = new ReportsClient(SPEC).customersByCountry(token);

    assertThat(statuses).doesNotContain(429);
    assertThat(response.statusCode()).isEqualTo(429);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Too many requests");
  }
}
