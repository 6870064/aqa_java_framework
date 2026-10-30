package ui;

import api.model.requests.InvoiceRequest;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.InvoiceDetailsPage;
import pages.model.InvoiceDetails;
import pages.model.PaymentMethod;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UI test of the invoice details page. The order comes from the API, see
 * {@link BaseInvoiceUiTest}.
 */
class InvoiceDetailsTest extends BaseInvoiceUiTest {

  @Test
  @DisplayName("[UI]. Toolshop. Invoice details: the page shows the data of the placed order")
  @Description("""
      1. A new customer buys a product through the API (precondition).
      2. Log in as the customer, open 'My invoices' and open the details of the invoice.
      3. Verify everything the page shows in one comparison: the number, the date, the total,
         the billing address, the payment method and the product line (name, quantity, unit
         price and line total).
      """)
  void invoiceDetailsShowTheDataOfTheOrderTest() {
    String invoiceNumber = order.invoice().invoiceNumber();
    InvoiceRequest request = order.request();
    InvoiceDetails expected = new InvoiceDetails(
        invoiceNumber,
        order.invoice().invoiceDate(),
        expectedTotal(),
        request.billingStreet(),
        request.billingPostalCode(),
        request.billingCity(),
        request.billingState(),
        request.billingCountry(),
        PaymentMethod.CASH_ON_DELIVERY.displayName(),
        List.of(new InvoiceDetails.Line(
            order.product().name(), order.quantity(), unitPrice(), expectedTotal())));

    InvoiceDetailsPage detailsPage = openInvoicesPage().openDetails(invoiceNumber);

    assertThat(detailsPage.getDetails())
        .as("details of the invoice '%s'", invoiceNumber)
        .usingRecursiveComparison()
        .withComparatorForType(Comparator.<BigDecimal>naturalOrder(), BigDecimal.class)
        .isEqualTo(expected);
  }
}
