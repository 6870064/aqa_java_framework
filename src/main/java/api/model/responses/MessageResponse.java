package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Contact message: the 200 of {@code POST /messages}, the body of {@code GET /messages/{id}} and an
 * item of {@code GET /messages}. Unknown fields are ignored. Fields an endpoint does not return
 * stay {@code null}: {@code user} and {@code replies} are not in the answer of
 * {@code POST /messages}, {@code replies} is not in the list, and {@code userId} is {@code null}
 * for an anonymous sender.
 *
 * @param id        message id (ULID)
 * @param userId    id of the logged-in sender, {@code null} for an anonymous one
 * @param name      sender name, if it was sent
 * @param email     sender email, if it was sent
 * @param subject   subject
 * @param message   text
 * @param status    {@code NEW}, {@code IN_PROGRESS} or {@code RESOLVED}
 * @param createdAt creation time, {@code yyyy-MM-dd HH:mm:ss}
 * @param user      the sender as a user, {@code null} for an anonymous sender
 * @param replies   replies, oldest first, only in {@code GET /messages/{id}}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MessageResponse(
    String id,
    @JsonProperty("user_id") String userId,
    String name,
    String email,
    String subject,
    String message,
    String status,
    @JsonProperty("created_at") String createdAt,
    UserResponse user,
    List<ReplyResponse> replies) {
}
