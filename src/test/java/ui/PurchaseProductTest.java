package ui;

import api.base.AuthTokens;
import api.client.InvoicesClient;
import api.client.ProductsClient;
import api.model.responses.InvoicePage;
import api.model.responses.InvoiceResponse;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pages.HomePage;
import pages.LoginPage;
import pages.ProductPage;
import pages.checkout.CartPage;
import pages.checkout.OrderConfirmationPage;
import pages.model.BillingAddress;
import enums.PaymentMethod;
import ui.support.ApiOrders;
import ui.support.TestCustomer;

import java.math.BigDecimal;
import java.util.Map;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * UI test of the purchase: a customer finds a product, buys it through the checkout and the order
 * is placed. What the user then sees in the invoice list and on the invoice page is covered by
 * {@link InvoiceListTest} and {@link InvoiceDetailsTest}, which get their order through the API.
 */
public class PurchaseProductTest extends BaseUITest {

  private static final Logger LOG = LoggerFactory.getLogger(PurchaseProductTest.class);

  /**
   * An address of the stand. The checkout refuses a city or a state that do not belong to the
   * postal code, so these values agree with the stand's postal code lookup.
   */
  private static final BillingAddress ADDRESS =
      new BillingAddress("PL", "54-610", "29", "Studzienna", "Mokrzyska", "lubuskie");

  private final ProductsClient products = new ProductsClient(SPEC);
  private final InvoicesClient invoices = new InvoicesClient(SPEC);

  /** Id of the product this test created, for the cleanup. */
  private String createdProductId;

  /**
   * Deletes the product the test created. Once an order has been placed the product is on its
   * invoice line and the API refuses to delete it (409), so it stays on the stand; that is
   * expected, and a failed cleanup never fails a passed test.
   */
  @AfterEach
  void deleteCreatedProduct() {
    if (createdProductId == null) {
      return;
    }
    try {
      int status = products.delete(createdProductId, AuthTokens.admin()).statusCode();
      if (status != 204 && status != 404) {
        LOG.info("Cleanup: product {} stays on the stand, DELETE /products/{} returned {}",
            createdProductId, createdProductId, status);
      }
    } catch (RuntimeException e) {
      LOG.warn("Cleanup: could not delete the product {}", createdProductId, e);
    }
  }

  @Test
  @DisplayName("[UI]. Toolshop. Purchase: a customer buys a product and the order is placed")
  @Description("""
      1. Register a customer and create a product in stock through the API (preconditions).
      2. Log in as the customer, find the product by its name and open it.
      3. Verify the price on the product page, add 5 units to the cart and open the cart.
      4. Verify the quantity, the unit price and the line price in the cart.
      5. Go through the checkout: sign-in, billing address, cash on delivery, confirm.
      6. Verify the confirmation message with the invoice number.
      7. Find the invoice by its number through the API and verify the address entered, the
         payment method and the total.
      """)
  void customerCanPurchaseProductTest() {
    int productAmount = 5;
    PaymentMethod paymentMethod = PaymentMethod.CASH_ON_DELIVERY;

    TestCustomer customer = ApiOrders.registerCustomer();
    ProductResponse product = ApiOrders.createProduct();
    createdProductId = product.id();
    String productTitle = product.name();
    double price = product.price();
    BigDecimal expectedUnitPrice = BigDecimal.valueOf(price);
    BigDecimal expectedTotal = expectedUnitPrice.multiply(BigDecimal.valueOf(productAmount));

    HomePage homePage = new LoginPage()
        .open()
        .loginAs(customer.email(), customer.password())
        .goToHomePage();

    ProductPage productPage = homePage.search(productTitle).openProduct(productTitle);
    assertThat(productPage.getProductPrice())
        .as("Price of '%s' on the product page (the price the product was created with)",
            productTitle)
        .isEqualTo(price);
    productPage.addToCart(productAmount);

    CartPage cartPage = productPage.openCart();
    assertAll(
        () -> assertThat(cartPage.getQuantity(productTitle))
            .as("Quantity of '%s' in the cart", productTitle)
            .isEqualTo(productAmount),
        () -> assertThat(cartPage.getUnitPrice(productTitle))
            .as("Unit price of '%s' in the cart", productTitle)
            .isEqualByComparingTo(expectedUnitPrice),
        () -> assertThat(cartPage.getLinePrice(productTitle))
            .as("Line price of '%s' in the cart", productTitle)
            .isEqualByComparingTo(expectedTotal));

    OrderConfirmationPage confirmation = cartPage
        .proceedToSignIn()
        .proceedToBillingAddress()
        .fillBillingAddress(ADDRESS)
        .proceedToPayment()
        .selectPaymentMethod(paymentMethod)
        .checkPayment()
        .confirm();
    assertThat(confirmation.getMessage())
        .as("order confirmation message")
        .matches("Thanks for your order! Your invoice number is INV-\\d+\\.");

    String invoiceNumber = confirmation.getInvoiceNumber();
    InvoiceResponse invoice = findInvoice(customer, invoiceNumber);
    assertSoftly(soft -> {
      soft.assertThat(invoice.invoiceNumber()).as("invoice number in the API")
          .isEqualTo(invoiceNumber);
      soft.assertThat(invoice.billingStreet()).as("billing street in the API")
          .isEqualTo(ADDRESS.street());
      soft.assertThat(invoice.billingCity()).as("billing city in the API")
          .isEqualTo(ADDRESS.city());
      soft.assertThat(invoice.billingState()).as("billing state in the API")
          .isEqualTo(ADDRESS.state());
      soft.assertThat(invoice.billingCountry()).as("billing country in the API")
          .isEqualTo(ADDRESS.countryCode());
      soft.assertThat(invoice.billingPostalCode()).as("billing postal code in the API")
          .isEqualTo(ADDRESS.postalCode());
      soft.assertThat(invoice.payment().paymentMethod()).as("payment method in the API")
          .isEqualTo(paymentMethod.value());
      soft.assertThat(BigDecimal.valueOf(invoice.total())).as("invoice total in the API")
          .isEqualByComparingTo(expectedTotal);
    });
  }

  /**
   * Finds the invoice of the customer by its number, through the API.
   */
  private InvoiceResponse findInvoice(TestCustomer customer, String invoiceNumber) {
    Response response = invoices.search(Map.of("q", invoiceNumber),
        AuthTokens.of(customer.email(), customer.password()));
    assertThat(response.statusCode())
        .as("search the invoice '%s' by its number", invoiceNumber)
        .isEqualTo(200);
    InvoicePage found = response.as(InvoicePage.class);
    assertThat(found.data()).as("invoices found by the number").hasSize(1);
    return found.data().get(0);
  }
}
