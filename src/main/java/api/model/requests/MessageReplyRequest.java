package api.model.requests;

/**
 * Request body of {@code POST /messages/{id}/reply}.
 *
 * <p>The field is required; {@code null} is sent as {@code null}, so negative tests can use it.
 *
 * @param message text of the reply, up to 250 characters, no subscript or superscript characters
 */
public record MessageReplyRequest(
    String message) {
}
