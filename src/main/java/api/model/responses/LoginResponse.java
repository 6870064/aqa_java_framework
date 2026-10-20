package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response of {@code POST /users/login}: the JWT and its metadata. Unknown fields are ignored, so
 * new fields added by the server do not break the tests.
 *
 * @param accessToken JWT to send as {@code Authorization: Bearer ...}
 * @param tokenType   token type, {@code bearer}
 * @param expiresIn   token lifetime in seconds
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LoginResponse(
    @JsonProperty("access_token") String accessToken,
    @JsonProperty("token_type") String tokenType,
    @JsonProperty("expires_in") Integer expiresIn) {
}