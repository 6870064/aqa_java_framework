package api.client;

import api.model.requests.ProductSpecRequest;
import api.model.requests.ProductSpecUpdateRequest;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop product specification endpoints:
 * {@code /products/{productId}/specs} and {@code /product-specs/names}. Returns raw responses;
 * assertions belong to the tests.
 *
 * <p>The write methods take an access token. {@code null} sends the request without the
 * {@code Authorization} header, which negative auth tests use.
 */
public class ProductSpecsClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public ProductSpecsClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Requests all specifications of a product.
   *
   * @param productId product id
   * @return the raw response of {@code GET /products/{productId}/specs}: 200 with a plain JSON
   *         array (empty for a product without specifications)
   */
  @Step("Get the specs of the product '{productId}'")
  public Response getSpecs(String productId) {
    return given()
        .spec(spec)
        .when()
        .get("/products/{productId}/specs", productId);
  }

  /**
   * Requests one specification of a product.
   *
   * @param productId product id
   * @param specId    specification id
   * @return the raw response of {@code GET /products/{productId}/specs/{specId}}: 200, or 404 for
   *         an unknown id or a specification of another product
   */
  @Step("Get the spec '{specId}' of the product '{productId}'")
  public Response getSpec(String productId, String specId) {
    return given()
        .spec(spec)
        .when()
        .get("/products/{productId}/specs/{specId}", productId, specId);
  }

  /**
   * Requests every distinct specification name with its values.
   *
   * @return the raw response of {@code GET /product-specs/names}: 200 with a plain JSON array
   */
  @Step("Get all spec names")
  public Response getSpecNames() {
    return given()
        .spec(spec)
        .when()
        .get("/product-specs/names");
  }

  /**
   * Adds a specification to a product.
   *
   * @param productId product id
   * @param request   specification data, serialized to the JSON body
   * @param token     access token, or {@code null} to send no token
   * @return the raw response of {@code POST /products/{productId}/specs}: 201 with the
   *         specification, 422 with the invalid fields, or 401 without a valid token
   */
  @Step("Add a spec to the product '{productId}'")
  public Response create(
      String productId, ProductSpecRequest request, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(request)
        .when()
        .post("/products/{productId}/specs", productId);
  }

  /**
   * Changes a specification; only the fields present in the body change.
   *
   * @param productId product id
   * @param specId    specification id
   * @param request   new values, serialized to the JSON body
   * @param token     access token, or {@code null} to send no token
   * @return the raw response of {@code PUT /products/{productId}/specs/{specId}}: 200 with
   *         {@code {"success":true}}, 422 for invalid values, 404 for an unknown specification
   */
  @Step("Replace the spec '{specId}' of the product '{productId}'")
  public Response update(
      String productId, String specId, ProductSpecUpdateRequest request,
      @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(request)
        .when()
        .put("/products/{productId}/specs/{specId}", productId, specId);
  }

  /**
   * Deletes a specification.
   *
   * @param productId product id
   * @param specId    specification id
   * @param token     access token, or {@code null} to send no token
   * @return the raw response of {@code DELETE /products/{productId}/specs/{specId}}: 204, or 401
   *         without a valid token
   */
  @Step("Delete the spec '{specId}' of the product '{productId}'")
  public Response delete(String productId, String specId, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .when()
        .delete("/products/{productId}/specs/{specId}", productId, specId);
  }

  private RequestSpecification authorized(String token) {
    RequestSpecification request = given().spec(spec);
    return token == null ? request : request.auth().oauth2(token);
  }
}
