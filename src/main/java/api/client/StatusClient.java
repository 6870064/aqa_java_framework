package api.client;

import io.qameta.allure.Step;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop health endpoint {@code GET /status}. Returns raw responses;
 * assertions belong to the tests.
 */
public class StatusClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public StatusClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Checks that the API is up.
   *
   * @return the raw response of {@code GET /status}: 200 with {@code version},
   *         {@code environment} and {@code app_name} in the JSON body
   */
  @Step("Get the API status")
  public Response getStatus() {
    return given()
        .spec(spec)
        .when()
        .get("/status");
  }
}
