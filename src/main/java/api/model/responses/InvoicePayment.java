package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Payment of an invoice, nested in {@link InvoiceResponse}. Unknown fields are ignored.
 *
 * @param paymentMethod  payment method; the only field of the invoice list
 * @param paymentDetails details of the method as they were sent: an object, or an empty array for
 *                       cash on delivery; only in {@code GET /invoices/{id}}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InvoicePayment(
    @JsonProperty("payment_method") String paymentMethod,
    @JsonProperty("payment_details") Object paymentDetails) {
}
