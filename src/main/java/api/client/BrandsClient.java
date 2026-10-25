package api.client;

import api.model.requests.BrandPatchRequest;
import api.model.requests.BrandRequest;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /brands} endpoints. Returns raw responses; assertions
 * belong to the tests.
 *
 * <p>The write methods take an access token. {@code null} sends the request without the
 * {@code Authorization} header, which negative auth tests use.
 */
public class BrandsClient {

  /** HTTP method of the Toolshop "query with a body" endpoints (RFC 10008). */
  private static final String QUERY = "QUERY";

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public BrandsClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Requests all brands.
   *
   * @return the raw response of {@code GET /brands}: 200 with a plain JSON array
   */
  @Step("Get all brands")
  public Response getBrands() {
    return given()
        .spec(spec)
        .when()
        .get("/brands");
  }

  /**
   * Requests one brand.
   *
   * @param id brand id
   * @return the raw response of {@code GET /brands/{id}}: 200, or 404 for an unknown id
   */
  @Step("Get the brand '{id}'")
  public Response getBrand(String id) {
    return given()
        .spec(spec)
        .when()
        .get("/brands/{id}", id);
  }

  /**
   * Searches brands by name.
   *
   * @param params query parameters: {@code q} (search text)
   * @return the raw response of {@code GET /brands/search}: 200 with a plain JSON array
   */
  @Step("Search brands")
  public Response search(Map<String, ?> params) {
    return given()
        .spec(spec)
        .queryParams(params)
        .when()
        .get("/brands/search");
  }

  /**
   * Searches brands by name with the HTTP {@code QUERY} method: the parameters of
   * {@link #search(Map)} in a JSON body.
   *
   * @param body query document, serialized to the JSON body
   * @return the raw response of {@code QUERY /brands/search}: 200 with a plain JSON array
   */
  @Step("QUERY-search brands")
  public Response querySearch(Map<String, ?> body) {
    return given()
        .spec(spec)
        .body(body)
        .when()
        .request(QUERY, "/brands/search");
  }

  /**
   * Sends {@code QUERY /brands/search} with a raw body and a content type of the caller's
   * choice, to check how the API treats a body that is not JSON.
   *
   * @param rawBody     body sent as is
   * @param contentType content type of the body
   * @return the raw response of {@code QUERY /brands/search}: 415 unless the type is JSON
   */
  @Step("QUERY-search brands with the content type '{contentType}'")
  public Response querySearch(String rawBody, String contentType) {
    return given()
        .spec(spec)
        .contentType(contentType)
        .body(rawBody)
        .when()
        .request(QUERY, "/brands/search");
  }

  /**
   * Creates a brand.
   *
   * @param brand brand data, serialized to the JSON body
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code POST /brands}: 201 with the brand, 422 for invalid
   *         fields, or 409 for a slug that is taken
   */
  @Step("Create a brand")
  public Response create(BrandRequest brand, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(brand)
        .when()
        .post("/brands");
  }

  /**
   * Replaces the fields of a brand.
   *
   * @param id    id of the brand to update
   * @param brand new brand data, serialized to the JSON body
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code PUT /brands/{id}}: 200 with {@code {"success":true}},
   *         422 for invalid fields, 409 for a slug that is taken, or 404 for an unknown id
   */
  @Step("Replace the brand '{id}'")
  public Response update(String id, BrandRequest brand, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(brand)
        .when()
        .put("/brands/{id}", id);
  }

  /**
   * Changes only the given fields of a brand.
   *
   * @param id      id of the brand to change
   * @param changes fields to change, serialized to the JSON body
   * @param token   access token, or {@code null} to send no token
   * @return the raw response of {@code PATCH /brands/{id}}: 200 with {@code {"success":true}},
   *         422 for invalid values, 409 for a slug that is taken, or 404 for an unknown id
   */
  @Step("Patch the brand '{id}'")
  public Response patch(
      String id, BrandPatchRequest changes, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(changes)
        .when()
        .patch("/brands/{id}", id);
  }

  /**
   * Deletes a brand. Only an admin may do it.
   *
   * @param id    id of the brand to delete
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code DELETE /brands/{id}}: 204 on success, 401 without a valid
   *         token, 403 for a non-admin, 404 for an unknown id, 409 if a product uses the brand
   */
  @Step("Delete the brand '{id}'")
  public Response delete(String id, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .when()
        .delete("/brands/{id}", id);
  }

  private RequestSpecification authorized(String token) {
    RequestSpecification request = given().spec(spec);
    return token == null ? request : request.auth().oauth2(token);
  }
}
