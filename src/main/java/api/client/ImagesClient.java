package api.client;

import io.qameta.allure.Step;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /images} endpoint. Returns raw responses; assertions belong
 * to the tests.
 */
public class ImagesClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public ImagesClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Requests all product images.
   *
   * @return the raw response of {@code GET /images}: 200 with a plain JSON array
   */
  @Step("Get all images")
  public Response getImages() {
    return given()
        .spec(spec)
        .when()
        .get("/images");
  }
}
