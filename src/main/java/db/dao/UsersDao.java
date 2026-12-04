package db.dao;

import db.DbClient;

import java.util.Optional;

/**
 * Read access to the {@code users} table. The API hides the password, role, {@code enabled} and
 * {@code failed_login_attempts}, so the database is the only place to verify them.
 */
public class UsersDao {

  /**
   * Finds a user by id.
   *
   * @param id user id (ULID)
   * @return the row, or empty if there is no user with this id
   */
  public Optional<UserRow> findById(String id) {
    return DbClient.queryOne(
        "SELECT id, email, password, role, enabled, failed_login_attempts FROM users WHERE id = ?",
        rs -> new UserRow(
            rs.getString("id"),
            rs.getString("email"),
            rs.getString("password"),
            rs.getString("role"),
            rs.getBoolean("enabled"),
            rs.getInt("failed_login_attempts")),
        id);
  }

  /**
   * Reads the failed login counter of an existing user.
   *
   * @param id user id (ULID)
   * @return value of {@code failed_login_attempts}
   * @throws IllegalStateException if there is no user with this id
   */
  public int failedLoginAttempts(String id) {
    return findById(id)
        .orElseThrow(() -> new IllegalStateException("No user " + id + " in the DB"))
        .failedLoginAttempts();
  }
}