package api.users;

import api.base.BaseAuthApiTest;
import api.client.UsersClient;
import api.model.responses.UserListItem;
import api.model.responses.UsersPage;
import io.restassured.response.Response;
import jdk.jfr.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public class GetAllUsersTests extends BaseAuthApiTest {


  /**
   * The admin gets the first page of users: the response carries consistent pagination metadata
   * and a list of distinct users, and never exposes a password.
   */
  @Test
  @DisplayName("GET /users?page=1 returns 200 and a consistent first page of users")
  @Description("""
      1. Log in as the admin and get an access token.
      2. Send GET /users?page=1 with the token.
      3. Verify the response status is 200.
      4. Verify 'current_page' equals the requested page and 'from' is 1.
      5. Verify 'data' is not empty and holds at most 'per_page' users.
      6. Verify 'last_page' equals total / per_page rounded up, and 'to' equals the number of users on the page.
      7. Verify the user ids on the page are unique.
      8. Verify the response body contains no 'password' field.
      """)
  void getAllUsersTest() {
    int pageNumber = 1;
    Response response = new UsersClient(SPEC).getAllUsers(pageNumber, adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    UsersPage page = response.as(UsersPage.class);

    assertAll(
        () -> assertThat(page.currentPage()).isEqualTo(pageNumber),
        () -> assertThat(page.data()).isNotEmpty().hasSizeLessThanOrEqualTo(page.perPage()),
        () -> assertThat(page.lastPage())
            .isEqualTo((int) Math.ceil((double) page.total() / page.perPage())),
        () -> assertThat(page.from()).isEqualTo(pageNumber),
        () -> assertThat(page.to()).isEqualTo(page.data().size()));

    assertAll(
        () -> assertThat(page.data()).extracting(UserListItem::id).doesNotHaveDuplicates(),
        () -> assertThat(response.asString()).doesNotContain("\"password\""));
  }

  /**
   * A request with a token the server cannot accept is rejected: the status is 401 and the
   * error message says the caller is unauthorized.
   */
  @Test
  @DisplayName("GET /users?page=1 returns 401 for an invalid token")
  @Description("""
      1. Send GET /users?page=1 with a Bearer token that is not a valid JWT.
      2. Verify the response status is 401.
      3. Verify the 'message' field of the error body is 'Unauthorized'.
      """)
  void getAllUsersByUnauthorisedTest() {
    int pageNumber = 1;
    Response response = new UsersClient(SPEC).getAllUsers(pageNumber, "adminToken()");

    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized");
  }
}
