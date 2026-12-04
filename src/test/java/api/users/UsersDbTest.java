package api.users;

import api.base.BaseUserApiTest;
import api.client.UsersClient;
import api.model.requests.LoginRequest;
import db.dao.UserRow;
import db.dao.UsersDao;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tags.Db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Checks the columns of the {@code users} table that the API never returns: how the password is
 * stored, the default role and the failed login counter.
 *
 * <p>Every test registers its own user; {@link BaseUserApiTest} deletes it afterwards. The tests use
 * at most two wrong passwords on purpose: the third locks the account, and the cleanup could then
 * no longer log in as the user to delete the user's favorites.
 */
@Db
public class UsersDbTest extends BaseUserApiTest {

  private final UsersDao usersDao = new UsersDao();
  private final UsersClient users = new UsersClient(SPEC);

  @Test
  @DisplayName("POST /users/register stores a hashed password and the default role")
  @Description("""
      1. Register a new user with POST /users/register.
      2. Read the row from the 'users' table by the returned id.
      3. Verify the email, role 'user', enabled = true and failed_login_attempts = 0.
      4. Verify the password is not stored as plain text but as a bcrypt hash.
      """)
  /**
   * Registration stores a bcrypt hash instead of the password and creates an enabled customer with
   * a zero failed login counter.
   */
  void registeredUserIsStoredWithHashedPasswordTest() {
    TestUser user = registerUser();

    UserRow row = usersDao.findById(user.id()).orElseThrow();

    assertAll(
        () -> assertThat(row.email()).as("email").isEqualTo(user.email()),
        () -> assertThat(row.role()).as("role").isEqualTo("user"),
        () -> assertThat(row.enabled()).as("enabled").isTrue(),
        () -> assertThat(row.failedLoginAttempts()).as("failed_login_attempts").isZero(),
        () -> assertThat(row.password()).as("password column")
            .isNotEqualTo(user.password())
            .startsWith("$2y$"));
  }
  @Test
  @DisplayName("A wrong password increments failed_login_attempts in the database")
  @Description("""
      1. Register a new user.
      2. Log in twice with a wrong password; verify each response is 401.
      3. Verify failed_login_attempts in the 'users' table is 2.
      """)
  /**
   * Every login with a wrong password increments {@code failed_login_attempts}.
   */
  void wrongPasswordIncrementsFailedAttemptsTest() {
    TestUser user = registerUser();
    LoginRequest wrong = new LoginRequest(user.email(), "Wrong-" + user.password());

    for (int i = 0; i < 2; i++) {
      assertThat(users.login(wrong).statusCode()).as("login with a wrong password").isEqualTo(401);
    }

    assertThat(usersDao.failedLoginAttempts(user.id())).as("failed_login_attempts").isEqualTo(2);
  }

  @Test
  @DisplayName("A successful login resets failed_login_attempts in the database")
  @Description("""
      1. Register a new user and log in twice with a wrong password.
      2. Log in with the correct password.
      3. Verify failed_login_attempts in the 'users' table is back to 0.
      """)
  /**
   * A login with the correct password resets {@code failed_login_attempts} to 0.
   */
  void successfulLoginResetsFailedAttemptsTest() {
    TestUser user = registerUser();
    LoginRequest wrong = new LoginRequest(user.email(), "Wrong-" + user.password());
    users.login(wrong);
    users.login(wrong);

    tokenOf(user);

    assertThat(usersDao.failedLoginAttempts(user.id())).as("failed_login_attempts").isZero();
  }
}