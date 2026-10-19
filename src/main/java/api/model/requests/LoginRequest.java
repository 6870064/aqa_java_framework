package api.model.requests;

/**
 * Request body of {@code POST /users/login}.
 *
 * @param email    account email
 * @param password account password
 */
public record LoginRequest(
    String email,
    String password) {
}