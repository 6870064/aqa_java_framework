package api.client;

import api.model.requests.ProductPatchRequest;
import api.model.requests.ProductRequest;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /products} endpoints. Returns raw responses; assertions
 * belong to the tests.
 *
 * <p>The write methods take an access token. {@code null} sends the request without the
 * {@code Authorization} header, which negative auth tests use.
 */
public class ProductsClient {

  /** HTTP method of the Toolshop "query with a body" endpoints (RFC 10008). */
  private static final String QUERY = "QUERY";

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public ProductsClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Requests one page of the product catalogue.
   *
   * @param page 1-based page number
   * @return the raw response of {@code GET /products?page=...}
   */
  @Step("Get the products of page {page}")
  public Response getProducts(int page) {
    return given()
        .spec(spec)
        .queryParam("page", page)
        .when()
        .get("/products");
  }

  /**
   * Requests the catalogue with arbitrary query parameters: {@code page}, {@code by_brand},
   * {@code by_category}, {@code is_rental}, {@code eco_friendly}, {@code sort}, {@code between}.
   *
   * @param params query parameters
   * @return the raw response of {@code GET /products}
   */
  @Step("Get the products with filters")
  public Response getProducts(Map<String, ?> params) {
    return given()
        .spec(spec)
        .queryParams(params)
        .when()
        .get("/products");
  }

  /**
   * Requests the catalogue with the HTTP {@code QUERY} method: the same parameters as in
   * {@link #getProducts(Map)}, but in a JSON body.
   *
   * @param body query document, serialized to the JSON body
   * @return the raw response of {@code QUERY /products}: 200 with a page
   */
  @Step("QUERY the products")
  public Response queryProducts(Map<String, ?> body) {
    return given()
        .spec(spec)
        .body(body)
        .when()
        .request(QUERY, "/products");
  }

  /**
   * Sends {@code QUERY /products} with a raw body and a content type of the caller's choice, to
   * check how the API treats a body that is not JSON.
   *
   * @param rawBody     body sent as is
   * @param contentType content type of the body
   * @return the raw response of {@code QUERY /products}: 415 unless the type is JSON
   */
  @Step("QUERY the products with the content type '{contentType}'")
  public Response queryProducts(String rawBody, String contentType) {
    return given()
        .spec(spec)
        .contentType(contentType)
        .body(rawBody)
        .when()
        .request(QUERY, "/products");
  }

  /**
   * Requests one product with its specifications.
   *
   * @param id product id
   * @return the raw response of {@code GET /products/{id}}: 200, or 404 for an unknown id
   */
  @Step("Get the product '{id}'")
  public Response getProduct(String id) {
    return given()
        .spec(spec)
        .when()
        .get("/products/{id}", id);
  }

  /**
   * Requests the products of the same category as the given one.
   *
   * @param id product id
   * @return the raw response of {@code GET /products/{id}/related}: 200 with a plain JSON array
   */
  @Step("Get the products related to '{id}'")
  public Response getRelatedProducts(String id) {
    return given()
        .spec(spec)
        .when()
        .get("/products/{id}/related", id);
  }

  /**
   * Searches products by name.
   *
   * @param params query parameters: {@code q} (search text) and {@code page}
   * @return the raw response of {@code GET /products/search}: 200 with a page
   */
  @Step("Search products")
  public Response search(Map<String, ?> params) {
    return given()
        .spec(spec)
        .queryParams(params)
        .when()
        .get("/products/search");
  }

  /**
   * Searches products by name with the HTTP {@code QUERY} method: the parameters of
   * {@link #search(Map)} in a JSON body.
   *
   * @param body query document, serialized to the JSON body
   * @return the raw response of {@code QUERY /products/search}: 200 with a page
   */
  @Step("QUERY-search products")
  public Response querySearch(Map<String, ?> body) {
    return given()
        .spec(spec)
        .body(body)
        .when()
        .request(QUERY, "/products/search");
  }

  /**
   * Sends {@code QUERY /products/search} with a raw body and a content type of the caller's
   * choice, to check how the API treats a body that is not JSON.
   *
   * @param rawBody     body sent as is
   * @param contentType content type of the body
   * @return the raw response of {@code QUERY /products/search}: 415 unless the type is JSON
   */
  @Step("QUERY-search products with the content type '{contentType}'")
  public Response querySearch(String rawBody, String contentType) {
    return given()
        .spec(spec)
        .contentType(contentType)
        .body(rawBody)
        .when()
        .request(QUERY, "/products/search");
  }

  /**
   * Creates a product.
   *
   * @param product product data, serialized to the JSON body
   * @param token   access token, or {@code null} to send no token
   * @return the raw response of {@code POST /products}: 201 with the product, or 422 with the
   *         invalid fields
   */
  @Step("Create a product")
  public Response create(ProductRequest product, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(product)
        .when()
        .post("/products");
  }

  /**
   * Replaces all fields of a product.
   *
   * @param id      id of the product to update
   * @param product new product data, serialized to the JSON body
   * @param token   access token, or {@code null} to send no token
   * @return the raw response of {@code PUT /products/{id}}: 200 with {@code {"success":true}},
   *         or 404 for an unknown id
   */
  @Step("Replace the product '{id}'")
  public Response update(
      String id, ProductRequest product, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(product)
        .when()
        .put("/products/{id}", id);
  }

  /**
   * Changes only the given fields of a product.
   *
   * @param id      id of the product to change
   * @param changes fields to change, serialized to the JSON body
   * @param token   access token, or {@code null} to send no token
   * @return the raw response of {@code PATCH /products/{id}}: 200 with {@code {"success":true}},
   *         422 for invalid values, or 404 for an unknown id
   */
  @Step("Patch the product '{id}'")
  public Response patch(
      String id, ProductPatchRequest changes, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(changes)
        .when()
        .patch("/products/{id}", id);
  }

  /**
   * Deletes a product. Only an admin may do it.
   *
   * @param id    id of the product to delete
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code DELETE /products/{id}}: 204 on success, 401 without a
   *         valid token, 403 for a non-admin, 404 for an unknown id
   */
  @Step("Delete the product '{id}'")
  public Response delete(String id, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .when()
        .delete("/products/{id}", id);
  }

  private RequestSpecification authorized(String token) {
    RequestSpecification request = given().spec(spec);
    return token == null ? request : request.auth().oauth2(token);
  }
}
