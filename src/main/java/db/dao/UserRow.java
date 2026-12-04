package db.dao;

/**
 * A row of the {@code users} table, with the columns the API keeps hidden and the tests check.
 *
 * @param id                  ULID primary key, the same value the API returns as {@code id}
 * @param email               login email
 * @param password            stored password: a bcrypt hash ({@code $2y$...}), never the plain text
 * @param role                {@code user} or {@code admin}
 * @param enabled             whether the account may log in
 * @param failedLoginAttempts wrong passwords in a row; at 3 the stand locks a non-admin account,
 *                            a successful login resets it to 0
 */
public record UserRow(
    String id,
    String email,
    String password,
    String role,
    boolean enabled,
    int failedLoginAttempts) {
}
