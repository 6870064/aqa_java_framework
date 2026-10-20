package api.client;

import api.model.requests.LoginRequest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /users} endpoints. Returns raw responses; assertions
 * belong to the tests.
 */
public class UsersClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public UsersClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Logs a user in.
   *
   * @param loginRequest credentials, serialized to the JSON body
   * @return the raw response of {@code POST /users/login}: 200 with the access token, or 401 for
   *         wrong credentials
   */
  public Response login(LoginRequest loginRequest) {
    return given()
        .spec(spec)
        .body(loginRequest)
        .when()
        .post("/users/login");
  }

  /**
   * Deletes a user. Only an admin may do it: the user itself gets 403.
   *
   * @param id         id of the user to delete
   * @param adminToken access token of an admin account
   * @return the raw response of {@code DELETE /users/{id}}: 204 on success, 403 for a non-admin
   */
  public Response delete(String id, String adminToken) {
    return given()
        .spec(spec)
        .auth().oauth2(adminToken)
        .when()
        .delete("/users/{id}", id);
  }
}
