package pages.model;

import java.math.BigDecimal;

/**
 * One row of the invoice list ({@code /account/invoices}).
 *
 * @param invoiceNumber  invoice number
 * @param billingAddress what the "Billing Address" column shows: only the street
 * @param invoiceDate    date and time as shown, e.g. {@code 2026-10-25 11:55:24}
 * @param total          total of the invoice
 */
public record InvoiceListRow(
    String invoiceNumber,
    String billingAddress,
    String invoiceDate,
    BigDecimal total) {
}
