package api.client;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /products} endpoints. Returns raw responses; assertions
 * belong to the tests.
 */
public class ProductsClient {

  private final RequestSpecification spec;

  public ProductsClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Requests one page of the product catalogue.
   *
   * @param page 1-based page number
   * @return the raw response of {@code GET /products?page=...}
   */
  public Response getProducts(int page) {
    return given()
        .spec(spec)
        .queryParam("page", page)
        .when()
        .get("/products");
  }
}
