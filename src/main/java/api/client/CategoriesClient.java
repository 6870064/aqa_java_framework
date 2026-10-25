package api.client;

import api.model.requests.CategoryPatchRequest;
import api.model.requests.CategoryRequest;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /categories} endpoints. Returns raw responses; assertions
 * belong to the tests.
 *
 * <p>The write methods take an access token. {@code null} sends the request without the
 * {@code Authorization} header, which negative auth tests use.
 */
public class CategoriesClient {

  /** HTTP method of the Toolshop "query with a body" endpoints (RFC 10008). */
  private static final String QUERY = "QUERY";

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public CategoriesClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Requests all categories as a flat list.
   *
   * @return the raw response of {@code GET /categories}: 200 with a plain JSON array
   */
  @Step("Get all categories")
  public Response getCategories() {
    return given()
        .spec(spec)
        .when()
        .get("/categories");
  }

  /**
   * Requests the category tree: the root categories with their children nested.
   *
   * @param params query parameters: {@code by_category_slug} (keeps only that root)
   * @return the raw response of {@code GET /categories/tree}: 200 with a JSON array of roots
   */
  @Step("Get the category tree")
  public Response getTree(Map<String, ?> params) {
    return given()
        .spec(spec)
        .queryParams(params)
        .when()
        .get("/categories/tree");
  }

  /**
   * Requests the category tree with the HTTP {@code QUERY} method: the parameters of
   * {@link #getTree(Map)} in a JSON body.
   *
   * @param body query document, serialized to the JSON body
   * @return the raw response of {@code QUERY /categories/tree}: 200 with a JSON array of roots
   */
  @Step("QUERY the category tree")
  public Response queryTree(Map<String, ?> body) {
    return given()
        .spec(spec)
        .body(body)
        .when()
        .request(QUERY, "/categories/tree");
  }

  /**
   * Sends {@code QUERY /categories/tree} with a raw body and a content type of the caller's
   * choice, to check how the API treats a body that is not JSON.
   *
   * @param rawBody     body sent as is
   * @param contentType content type of the body
   * @return the raw response of {@code QUERY /categories/tree}: 415 unless the type is JSON
   */
  @Step("QUERY the category tree with the content type '{contentType}'")
  public Response queryTree(String rawBody, String contentType) {
    return given()
        .spec(spec)
        .contentType(contentType)
        .body(rawBody)
        .when()
        .request(QUERY, "/categories/tree");
  }

  /**
   * Requests one category with its children nested.
   *
   * @param id category id
   * @return the raw response of {@code GET /categories/tree/{id}}: 200, or 404 for an unknown id
   */
  @Step("Get the category tree of '{id}'")
  public Response getCategoryTree(String id) {
    return given()
        .spec(spec)
        .when()
        .get("/categories/tree/{id}", id);
  }

  /**
   * Searches categories by name.
   *
   * @param params query parameters: {@code q} (search text)
   * @return the raw response of {@code GET /categories/search}: 200 with a plain JSON array
   */
  @Step("Search categories")
  public Response search(Map<String, ?> params) {
    return given()
        .spec(spec)
        .queryParams(params)
        .when()
        .get("/categories/search");
  }

  /**
   * Searches categories by name with the HTTP {@code QUERY} method: the parameters of
   * {@link #search(Map)} in a JSON body.
   *
   * @param body query document, serialized to the JSON body
   * @return the raw response of {@code QUERY /categories/search}: 200 with a plain JSON array
   */
  @Step("QUERY-search categories")
  public Response querySearch(Map<String, ?> body) {
    return given()
        .spec(spec)
        .body(body)
        .when()
        .request(QUERY, "/categories/search");
  }

  /**
   * Sends {@code QUERY /categories/search} with a raw body and a content type of the caller's
   * choice, to check how the API treats a body that is not JSON.
   *
   * @param rawBody     body sent as is
   * @param contentType content type of the body
   * @return the raw response of {@code QUERY /categories/search}: 415 unless the type is JSON
   */
  @Step("QUERY-search categories with the content type '{contentType}'")
  public Response querySearch(String rawBody, String contentType) {
    return given()
        .spec(spec)
        .contentType(contentType)
        .body(rawBody)
        .when()
        .request(QUERY, "/categories/search");
  }

  /**
   * Creates a category.
   *
   * @param category category data, serialized to the JSON body
   * @param token    access token, or {@code null} to send no token
   * @return the raw response of {@code POST /categories}: 201 with the category, 422 for invalid
   *         fields, or 409 for a slug that is taken
   */
  @Step("Create a category")
  public Response create(CategoryRequest category, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(category)
        .when()
        .post("/categories");
  }

  /**
   * Replaces the fields of a category.
   *
   * @param id       id of the category to update
   * @param category new category data, serialized to the JSON body
   * @param token    access token, or {@code null} to send no token
   * @return the raw response of {@code PUT /categories/{id}}: 200 with {@code {"success":true}},
   *         422 for invalid fields, 409 for a slug that is taken, or 404 for an unknown id
   */
  @Step("Replace the category '{id}'")
  public Response update(
      String id, CategoryRequest category, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(category)
        .when()
        .put("/categories/{id}", id);
  }

  /**
   * Changes only the given fields of a category.
   *
   * @param id      id of the category to change
   * @param changes fields to change, serialized to the JSON body
   * @param token   access token, or {@code null} to send no token
   * @return the raw response of {@code PATCH /categories/{id}}: 200 with {@code {"success":true}},
   *         422 for invalid values, 409 for a slug that is taken, or 404 for an unknown id
   */
  @Step("Patch the category '{id}'")
  public Response patch(
      String id, CategoryPatchRequest changes, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(changes)
        .when()
        .patch("/categories/{id}", id);
  }

  /**
   * Deletes a category. Only an admin may do it.
   *
   * @param id    id of the category to delete
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code DELETE /categories/{id}}: 204 on success, 401 without a
   *         valid token, 403 for a non-admin, 404 for an unknown id, 409 if the category has
   *         subcategories or a product uses it
   */
  @Step("Delete the category '{id}'")
  public Response delete(String id, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .when()
        .delete("/categories/{id}", id);
  }

  private RequestSpecification authorized(String token) {
    RequestSpecification request = given().spec(spec);
    return token == null ? request : request.auth().oauth2(token);
  }
}
