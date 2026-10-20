package api.model.responses;

import api.model.requests.Address;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * User returned by the API (201 of {@code POST /users/register}). Unknown fields are ignored, so
 * new fields added by the server do not break the tests. Fields the endpoint does not return
 * (for example {@code provider}) stay {@code null}.
 *
 * @param firstName           first name
 * @param lastName            last name
 * @param address             postal address
 * @param phone               phone number, only if it was sent
 * @param dob                 date of birth, {@code yyyy-MM-dd}
 * @param email               account email
 * @param id                  user id (ULID)
 * @param provider            auth provider
 * @param totpEnabled         whether two-factor authentication is on
 * @param enabled             whether the account is enabled
 * @param failedLoginAttempts number of failed logins
 * @param createdAt           creation time, {@code yyyy-MM-dd HH:mm:ss}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserResponse(
    @JsonProperty("first_name") String firstName,
    @JsonProperty("last_name") String lastName,
    Address address,
    String phone,
    String dob,
    String email,
    String id,
    String provider,
    @JsonProperty("totp_enabled") Boolean totpEnabled,
    Boolean enabled,
    @JsonProperty("failed_login_attempts") Integer failedLoginAttempts,
    @JsonProperty("created_at") String createdAt) {
}
