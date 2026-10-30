package api.status;

import api.base.BaseApiTest;
import api.client.StatusClient;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tags.Smoke;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * API smoke test: the Toolshop backend is up and identifies itself.
 */
@Smoke
public class HealthCheckTest extends BaseApiTest {

  @Test
  @DisplayName("GET /status returns 200 and the Toolshop app name")
  @Description("""
      1. Send GET /status.
      2. Verify the response status is 200.
      3. Verify the body field 'app_name' is 'Toolshop'.
      """)
  void statusReturnsAppNameTest() {
    Response response = new StatusClient(SPEC).getStatus();

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getString("app_name")).isEqualTo("Toolshop");
  }
}
