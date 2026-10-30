package ui;

import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.InvoicesPage;
import pages.model.InvoiceListRow;

import java.math.BigDecimal;
import java.util.Comparator;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UI test of the invoice list. The order comes from the API, see {@link BaseInvoiceUiTest}.
 */
class InvoiceListTest extends BaseInvoiceUiTest {

  @Test
  @DisplayName("[UI]. Toolshop. Invoice list: a placed order is listed with its address, date"
      + " and total")
  @Description("""
      1. A new customer buys a product through the API (precondition).
      2. Log in as the customer and open 'My invoices' from the user menu.
      3. Verify the row of the invoice: its number, the billing street, the date and the total.
      """)
  void placedOrderIsListedInMyInvoicesTest() {
    String invoiceNumber = order.invoice().invoiceNumber();
    InvoiceListRow expected = new InvoiceListRow(
        invoiceNumber,
        order.request().billingStreet(),
        order.invoice().invoiceDate(),
        expectedTotal());

    InvoicesPage invoicesPage = openInvoicesPage();

    assertThat(invoicesPage.getRow(invoiceNumber))
        .as("row of the invoice '%s' in the invoice list", invoiceNumber)
        .usingRecursiveComparison()
        .withComparatorForType(Comparator.<BigDecimal>naturalOrder(), BigDecimal.class)
        .isEqualTo(expected);
  }
}
