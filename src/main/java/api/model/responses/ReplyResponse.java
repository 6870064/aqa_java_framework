package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Reply to a contact message: the 201 of {@code POST /messages/{id}/reply} and an item of
 * {@code replies} in {@link MessageResponse}. Unknown fields are ignored; {@code user} is only
 * in the message.
 *
 * @param id        reply id (ULID)
 * @param message   text of the reply
 * @param createdAt creation time, {@code yyyy-MM-dd HH:mm:ss}
 * @param user      who wrote the reply, only in the message
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReplyResponse(
    String id,
    String message,
    @JsonProperty("created_at") String createdAt,
    UserResponse user) {
}
