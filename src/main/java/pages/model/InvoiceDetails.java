package pages.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Everything the invoice details page shows about an invoice, as one value, so that a test can
 * compare the whole page with the expected invoice in a single assertion.
 *
 * <p>Money is {@link BigDecimal}: compare it with a comparator that ignores the scale
 * ({@code 14.1} equals {@code 14.10}).
 *
 * @param invoiceNumber invoice number, e.g. {@code INV-2026000358}
 * @param invoiceDate   date and time as shown, e.g. {@code 2026-10-25 11:55:24}
 * @param total         total of the invoice
 * @param street        billing street
 * @param postalCode    billing postal code
 * @param city          billing city
 * @param state         billing state
 * @param country       billing country code
 * @param paymentMethod payment method as shown, e.g. {@code Cash on Delivery}
 * @param lines         product lines, in the order of the page
 */
public record InvoiceDetails(
    String invoiceNumber,
    String invoiceDate,
    BigDecimal total,
    String street,
    String postalCode,
    String city,
    String state,
    String country,
    String paymentMethod,
    List<Line> lines) {

  /**
   * One line of the products table.
   *
   * @param product   product name
   * @param quantity  ordered quantity
   * @param unitPrice price of one unit
   * @param total     price of the line, unit price times quantity
   */
  public record Line(String product, int quantity, BigDecimal unitPrice, BigDecimal total) {
  }
}
