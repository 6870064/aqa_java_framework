package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Address found by {@code GET /postcode-lookup}. Unknown fields are ignored. On the local stand
 * the address is made up by a generator, but the same country and postcode always give the same
 * city and state; the invoice billing address must match them.
 *
 * @param street      street name
 * @param houseNumber house number, the requested one if it was sent
 * @param city        city of the postcode
 * @param state       state or region of the postcode, may be empty
 * @param country     the requested country, in upper case
 * @param postcode    the requested postcode
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PostcodeLookupResponse(
    String street,
    @JsonProperty("house_number") String houseNumber,
    String city,
    String state,
    String country,
    String postcode) {
}
