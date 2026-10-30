package ui.support;

import api.model.requests.InvoiceRequest;
import api.model.responses.InvoiceResponse;
import api.model.responses.ProductResponse;

/**
 * An order placed through the API: what was sent and what the API answered.
 *
 * @param customer the customer who owns the invoice
 * @param request  the invoice request that was sent: billing address and payment method
 * @param invoice  the created invoice, with the generated number and date
 * @param product  the product that was bought
 * @param quantity how many units of the product were bought
 */
public record PlacedOrder(
    TestCustomer customer,
    InvoiceRequest request,
    InvoiceResponse invoice,
    ProductResponse product,
    int quantity) {
}
