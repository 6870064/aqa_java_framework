package api.client;

import io.qameta.allure.Step;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code GET /postcode-lookup} endpoint. Returns raw responses;
 * assertions belong to the tests.
 */
public class PostcodeClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public PostcodeClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Looks an address up by country and postcode.
   *
   * @param params query parameters: {@code country}, {@code postcode} and optionally
   *               {@code house_number}
   * @return the raw response of {@code GET /postcode-lookup}: 200 with the address, or 422
   */
  @Step("Look up a postal code")
  public Response lookup(Map<String, ?> params) {
    return given()
        .spec(spec)
        .queryParams(params)
        .when()
        .get("/postcode-lookup");
  }
}
