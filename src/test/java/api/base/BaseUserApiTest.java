package api.base;

import api.client.FavoritesClient;
import api.client.RegisterUserClient;
import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.requests.UserRequest;
import api.model.responses.FavoriteResponse;
import api.model.responses.LoginResponse;
import helpers.UserRequestFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for API tests that need ordinary users of their own (favorites, contact messages):
 * registers a fresh user per call and removes the users after the test.
 *
 * <p>The seeded customer is never used, so a test cannot disturb the data other tests read, and
 * two tests never share a user (parallel-safe). JUnit makes a new instance of the class per test,
 * so the list of users is private to one test.
 */
public abstract class BaseUserApiTest extends BaseAuthApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(BaseUserApiTest.class);

  /**
   * A user a test registered.
   *
   * @param id       user id
   * @param email    login email
   * @param password login password
   */
  protected record TestUser(String id, String email, String password) {
  }

  /** Users this test registered. */
  private final List<TestUser> registeredUsers = new ArrayList<>();

  /**
   * Deletes the users the finished test registered. The API refuses to delete a user who still has
   * favorites or who wrote a reply (409), so the favorites go first, with the user's own token.
   * A user who wrote a reply stays on the stand (logged, not thrown): cleanup problems must not
   * turn a passed test into a failed one.
   */
  @AfterEach
  void deleteRegisteredUsers() {
    if (registeredUsers.isEmpty()) {
      return;
    }
    try {
      String adminToken = adminToken();
      for (TestUser user : registeredUsers) {
        deleteUser(user, adminToken);
      }
    } catch (RuntimeException e) {
      LOG.warn("Cleanup: could not delete users {}", registeredUsers, e);
    }
  }

  /**
   * Registers a new user with random data as a precondition of a test and schedules the user's
   * deletion.
   *
   * @return the new user
   */
  protected TestUser registerUser() {
    UserRequest request = UserRequestFactory.valid();
    Response response = new RegisterUserClient(SPEC).register(request);
    assertThat(response.statusCode()).as("precondition: register a user").isEqualTo(201);
    TestUser user = new TestUser(response.jsonPath().getString("id"), request.email(),
        request.password());
    registeredUsers.add(user);
    return user;
  }

  /**
   * Logs the user in. The token lives 300 s, so every caller gets a fresh one.
   *
   * @param user a user from {@link #registerUser()}
   * @return access token of the user
   */
  protected String tokenOf(TestUser user) {
    Response response = new UsersClient(SPEC).login(new LoginRequest(user.email(), user.password()));
    assertThat(response.statusCode()).as("precondition: log in as " + user.email()).isEqualTo(200);
    return response.as(LoginResponse.class).accessToken();
  }

  private void deleteUser(TestUser user, String adminToken) {
    try {
      FavoritesClient favorites = new FavoritesClient(SPEC);
      String token = tokenOf(user);
      for (FavoriteResponse favorite : favorites.getFavorites(token).as(FavoriteResponse[].class)) {
        favorites.delete(favorite.id(), token);
      }
      int status = new UsersClient(SPEC).delete(user.id(), adminToken).statusCode();
      if (status != 204) {
        LOG.warn("Cleanup: DELETE /users/{} returned {}", user.id(), status);
      }
    } catch (RuntimeException e) {
      LOG.warn("Cleanup: could not delete user {}", user.id(), e);
    }
  }
}
