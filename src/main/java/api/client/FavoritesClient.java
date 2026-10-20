package api.client;

import api.model.requests.FavoriteRequest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /favorites} endpoints. Returns raw responses; assertions
 * belong to the tests.
 *
 * <p>Every endpoint needs the access token of the user whose favorites it handles. {@code null}
 * sends the request without the {@code Authorization} header, which negative auth tests use.
 */
public class FavoritesClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public FavoritesClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Requests the favorites of the token's user.
   *
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /favorites}: 200 with a plain JSON array, or 401
   */
  public Response getFavorites(String token) {
    return authorized(token)
        .when()
        .get("/favorites");
  }

  /**
   * Adds a product to the favorites of the token's user.
   *
   * @param favorite product to add, serialized to the JSON body
   * @param token    access token, or {@code null} to send no token
   * @return the raw response of {@code POST /favorites}: 201 with the favorite, 422 for an
   *         invalid product, 409 if it is already a favorite, or 401
   */
  public Response create(FavoriteRequest favorite, String token) {
    return authorized(token)
        .body(favorite)
        .when()
        .post("/favorites");
  }

  /**
   * Requests one favorite.
   *
   * @param id    favorite id
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /favorites/{id}}: 200, 404 for an unknown id, or 401
   */
  public Response getFavorite(String id, String token) {
    return authorized(token)
        .when()
        .get("/favorites/{id}", id);
  }

  /**
   * Removes a favorite of the token's user.
   *
   * @param id    favorite id
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code DELETE /favorites/{id}}: 204 on success, or 401
   */
  public Response delete(String id, String token) {
    return authorized(token)
        .when()
        .delete("/favorites/{id}", id);
  }

  private RequestSpecification authorized(String token) {
    RequestSpecification request = given().spec(spec);
    return token == null ? request : request.auth().oauth2(token);
  }
}
