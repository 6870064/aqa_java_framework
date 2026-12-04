package db.dao;

import db.DbClient;

import java.util.Optional;

public class UsersDao {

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

  public int failedLoginAttempts(String id) {
    return findById(id)
        .orElseThrow(() -> new IllegalStateException("No user " + id + " in the DB"))
        .failedLoginAttempts();
  }
}