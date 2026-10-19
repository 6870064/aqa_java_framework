package api;

import api.client.StatusClient;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * API smoke test: the Toolshop backend is up and identifies itself.
 */
public class HealthCheckTest extends BaseApiTest {

  @Test
  @DisplayName("GET /status returns 200 and the Toolshop app name")
  void statusReturnsAppName() {
    Response response = new StatusClient(SPEC).getStatus();
    response.then().log().all();

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getString("app_name")).isEqualTo("Toolshop");
  }
}
