package ui;

import api.client.ProductsClient;
import config.Config;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;
import pages.AccountPage;
import pages.CartPage;
import pages.HomePage;
import pages.LoginPage;
import pages.ProductPage;

import java.math.BigDecimal;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;

public class PurchaseProductTest extends BaseUITest {
  ProductsClient products = new ProductsClient(SPEC);

  String email = Config.customerEmail();
  String password = Config.customerPassword();

  String productTitle = "Combination Pliers";

  @Test
  void customerCanPurchaseProductTest() {
    int productAmount = 5;
    String countryCode = "PL";
    String postalCode = "54-610";
    String houseNumber = "29";
    String street = "Studzienna";
    String city = "Kraków";
    String state = "Lubuskie";
    String paymentMethod = "cash-on-delivery";

    AccountPage accountPage = new LoginPage()
        .open()
        .loginAs(email, password);

    HomePage homePage = accountPage.goToHomePage();

    ProductPage productPage = homePage.openProduct(productTitle);
    String url = productPage.getCurrentUrl();
    String id = url.substring(url.lastIndexOf('/') + 1);

    Response response = products.getProduct(id);
    double price = response.jsonPath().getDouble("price");

    assertThat(productPage.getProductPrice())
        .as("Price of '%s' on the product page (expected from the API)", productTitle)
        .isEqualTo(price);
    productPage.addToCart(productAmount);

    CartPage cartPage = productPage.openCart();
    assertThat(cartPage.getQuantity(productTitle))
        .as("Quantity of '%s' in the cart", productTitle)
        .isEqualTo(productAmount);

    BigDecimal expectedUnitPrice = BigDecimal.valueOf(price);
    assertThat(cartPage.getUnitPrice(productTitle))
        .as("Unit price of '%s' in the cart", productTitle)
        .isEqualByComparingTo(expectedUnitPrice);

    assertThat(cartPage.getLinePrice(productTitle))
        .as("Line price of '%s' in the cart", productTitle)
        .isEqualByComparingTo(expectedUnitPrice.multiply(BigDecimal.valueOf(productAmount)));

    cartPage.proceedToSignIn();
    cartPage.proceedToBillingAddress();
    cartPage.fillBillingAddress(countryCode, postalCode, houseNumber, street, city, state);
    cartPage.proceedToPayment();
    cartPage.selectPaymentMethod(paymentMethod);
    cartPage.checkPayment();
    cartPage.confirm();
    assertThat(cartPage.getOrderConfirmation())
        .as("order confirmation message")
        .matches("Thanks for your order! Your invoice number is INV-\\d+\\.");
  }
}
