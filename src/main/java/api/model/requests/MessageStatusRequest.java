package api.model.requests;

/**
 * Request body of {@code PUT /messages/{id}/status}.
 *
 * <p>The field is required; {@code null} is sent as {@code null}, so negative tests can use it.
 *
 * @param status {@code NEW}, {@code IN_PROGRESS} or {@code RESOLVED}, upper case
 */
public record MessageStatusRequest(
    String status) {
}
