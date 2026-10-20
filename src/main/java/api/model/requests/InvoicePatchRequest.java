package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code PATCH /invoices/{id}}. Every field is optional: only the fields that are
 * not {@code null} are sent, and the API changes only those.
 *
 * @param billingStreet     new street, up to 70 characters
 * @param billingCity       new city, up to 40 characters
 * @param billingState      new state, up to 40 characters
 * @param billingCountry    new country, up to 40 characters
 * @param billingPostalCode new postal code, up to 10 characters
 * @param invoiceDate       new date, {@code yyyy-MM-dd}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InvoicePatchRequest(
    @JsonProperty("billing_street") String billingStreet,
    @JsonProperty("billing_city") String billingCity,
    @JsonProperty("billing_state") String billingState,
    @JsonProperty("billing_country") String billingCountry,
    @JsonProperty("billing_postal_code") String billingPostalCode,
    @JsonProperty("invoice_date") String invoiceDate) {

  /**
   * @param street new street
   * @return a request that changes only the street
   */
  public static InvoicePatchRequest ofStreet(String street) {
    return new InvoicePatchRequest(street, null, null, null, null, null);
  }

  /**
   * @param city new city
   * @return a request that changes only the city
   */
  public static InvoicePatchRequest ofCity(String city) {
    return new InvoicePatchRequest(null, city, null, null, null, null);
  }

  /**
   * @param date new date, {@code yyyy-MM-dd}
   * @return a request that changes only the invoice date
   */
  public static InvoicePatchRequest ofInvoiceDate(String date) {
    return new InvoicePatchRequest(null, null, null, null, null, date);
  }
}
