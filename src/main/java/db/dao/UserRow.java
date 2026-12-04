package db.dao;

public record UserRow(
    String id,
    String email,
    String password,
    String role,
    boolean enabled,
    int failedLoginAttempts) {
}
