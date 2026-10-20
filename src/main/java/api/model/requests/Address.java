package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Postal address of a user, used in the request and in the response of {@code POST /users/register}.
 *
 * <p>Optional fields ({@code houseNumber}, {@code state}) are left out of the JSON when
 * {@code null}, because the API answers 422 to an explicit {@code null} there.
 *
 * @param street      street name
 * @param houseNumber house number, optional
 * @param city        city
 * @param state       state or region, optional
 * @param country     country code, for example {@code AT}
 * @param postalCode  postal code, validated against the country
 */
public record Address(
    String street,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("house_number") String houseNumber,
    String city,
    @JsonInclude(JsonInclude.Include.NON_NULL) String state,
    String country,
    @JsonProperty("postal_code") String postalCode) {
}
