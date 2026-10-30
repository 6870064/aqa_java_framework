package ui;

import api.model.responses.ProductResponse;
import org.junit.jupiter.api.BeforeEach;
import pages.InvoicesPage;
import pages.LoginPage;
import ui.support.ApiOrders;
import ui.support.PlacedOrder;
import ui.support.TestCustomer;

import java.math.BigDecimal;

/**
 * Base class for UI tests of what the user sees after an order: the invoice list and the invoice
 * details.
 *
 * <p>Before every test a new customer buys a new product through the API, so the test starts with
 * exactly one known order and goes straight to the pages it is about. It does not click through
 * the checkout; the purchase itself is covered by {@link PurchaseProductTest}.
 */
abstract class BaseInvoiceUiTest extends BaseUITest {

  /** Units of the product the customer buys. */
  protected static final int QUANTITY = 3;

  /** The order of the current test. */
  protected PlacedOrder order;

  @BeforeEach
  void placeOrderThroughApi() {
    TestCustomer customer = ApiOrders.registerCustomer();
    ProductResponse product = ApiOrders.createProduct();
    order = ApiOrders.placeOrder(customer, product, QUANTITY);
  }

  /**
   * Logs in as the customer of the order and opens the invoice list from the user menu.
   *
   * @return the invoice list page
   */
  protected InvoicesPage openInvoicesPage() {
    return new LoginPage()
        .open()
        .loginAs(order.customer().email(), order.customer().password())
        .header()
        .openInvoices();
  }

  /**
   * @return the unit price of the bought product
   */
  protected BigDecimal unitPrice() {
    return BigDecimal.valueOf(order.product().price());
  }

  /**
   * @return the total of the order: the unit price times the quantity, there is no discount
   */
  protected BigDecimal expectedTotal() {
    return unitPrice().multiply(BigDecimal.valueOf(order.quantity()));
  }
}
