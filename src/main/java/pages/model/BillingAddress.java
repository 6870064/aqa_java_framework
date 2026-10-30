package pages.model;

/**
 * Billing address entered at the checkout.
 *
 * <p>The checkout form looks the street, the city and the state up from the postal code and the
 * house number, and the API refuses an order whose city or state do not belong to the postal code.
 * So the values must be consistent: take them from {@code GET /postcode-lookup} or from a
 * known address of the stand.
 *
 * @param countryCode two-letter code of the country, e.g. {@code PL}
 * @param postalCode  postal code, e.g. {@code 54-610}
 * @param houseNumber house number, e.g. {@code 29}
 * @param street      street, e.g. {@code Studzienna}
 * @param city        city, e.g. {@code Mokrzyska}
 * @param state       state, e.g. {@code lubuskie}
 */
public record BillingAddress(
    String countryCode,
    String postalCode,
    String houseNumber,
    String street,
    String city,
    String state) {
}
