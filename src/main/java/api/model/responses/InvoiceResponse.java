package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Invoice: the 201 of {@code POST /invoices} and {@code POST /invoices/guest}, the body of
 * {@code GET /invoices/{id}} and an item of {@code GET /invoices} and of the search. Unknown fields
 * are ignored. Fields an endpoint does not return stay {@code null}: the 201 has no {@code status},
 * {@code invoicelines} and {@code payment}; the list has no {@code ecoDiscount*}, {@code
 * statusMessage} and payment details.
 *
 * @param id                           invoice id (ULID)
 * @param userId                       id of the buyer, {@code null} for a guest invoice
 * @param invoiceNumber                number such as {@code INV-2026000004}, used by the PDF endpoints
 * @param invoiceDate                  date of the invoice
 * @param status                       order status, starts as {@code AWAITING_FULFILLMENT}
 * @param statusMessage                note for the customer
 * @param subtotal                     sum of the lines
 * @param total                        amount to pay after the discounts
 * @param billingStreet                billing street
 * @param billingCity                  billing city
 * @param billingState                 billing state
 * @param billingCountry               billing country
 * @param billingPostalCode            billing postal code
 * @param additionalDiscountPercentage cart discount in percent (15 for rental plus regular items)
 * @param additionalDiscountAmount     that discount as money
 * @param ecoDiscountPercentage        eco discount in percent
 * @param ecoDiscountAmount            that discount as money
 * @param invoicelines                 lines of the invoice
 * @param payment                      payment of the invoice
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InvoiceResponse(
    String id,
    @JsonProperty("user_id") String userId,
    @JsonProperty("invoice_number") String invoiceNumber,
    @JsonProperty("invoice_date") String invoiceDate,
    String status,
    @JsonProperty("status_message") String statusMessage,
    Double subtotal,
    Double total,
    @JsonProperty("billing_street") String billingStreet,
    @JsonProperty("billing_city") String billingCity,
    @JsonProperty("billing_state") String billingState,
    @JsonProperty("billing_country") String billingCountry,
    @JsonProperty("billing_postal_code") String billingPostalCode,
    @JsonProperty("additional_discount_percentage") Double additionalDiscountPercentage,
    @JsonProperty("additional_discount_amount") Double additionalDiscountAmount,
    @JsonProperty("eco_discount_percentage") Double ecoDiscountPercentage,
    @JsonProperty("eco_discount_amount") Double ecoDiscountAmount,
    List<InvoiceLine> invoicelines,
    InvoicePayment payment) {
}
