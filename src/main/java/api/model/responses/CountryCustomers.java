package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Row of {@code GET /reports/customers-by-country}. Unknown fields are ignored.
 *
 * @param amount  number of customers of the country
 * @param country country as the customers typed it (not normalised: "AT" and "Austria" differ)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CountryCustomers(
    Integer amount,
    String country) {
}
