package pages.checkout;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.BasePage;

import java.math.BigDecimal;

/**
 * First step of the checkout: the cart ({@code /checkout}) with the products, their quantities and
 * prices.
 *
 * <p>The checkout is a wizard whose steps share one URL; every step is a page object of its own and
 * the method that leaves a step returns the next one: {@link CartPage}, {@link CheckoutSignInPage},
 * {@link BillingAddressPage}, {@link PaymentPage}, {@link OrderConfirmationPage}.
 */
public class CartPage extends BasePage {

  /**
   * Line of a product in the cart. The title cell ends with a non-breaking space, which
   * {@code normalize-space()} does not remove, so it is replaced with a plain space first.
   */
  private static final String ROW_BY_TITLE =
      "//tr[.//span[@data-test='product-title' "
          + "and normalize-space(translate(., ' ', ' '))='%s']]";

  private static final By PROCEED_TO_SIGN_IN = By.cssSelector("[data-test='proceed-1']");

  private static By quantityInput(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//input[@data-test='product-quantity']");
  }

  private static By unitPrice(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//span[@data-test='product-price']");
  }

  private static By linePrice(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//span[@data-test='line-price']");
  }

  /**
   * Waits until the cart step is shown.
   */
  public CartPage() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(PROCEED_TO_SIGN_IN));
  }

  /**
   * Reads the quantity of a product in the cart.
   *
   * @param title product name, as shown in the cart
   * @return quantity
   */
  @Step("Read the quantity of '{title}' in the cart")
  public int getQuantity(String title) {
    return Integer.parseInt(
        wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput(title)))
            .getAttribute("value"));
  }

  /**
   * Reads the unit price of a product in the cart.
   *
   * @param title product name, as shown in the cart
   * @return unit price without the currency sign
   */
  @Step("Read the unit price of '{title}' in the cart")
  public BigDecimal getUnitPrice(String title) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(unitPrice(title)))
            .getText().replace("$", "").trim());
  }

  /**
   * Reads the price of a product line in the cart (unit price times quantity).
   *
   * @param title product name, as shown in the cart
   * @return line price without the currency sign
   */
  @Step("Read the line price of '{title}' in the cart")
  public BigDecimal getLinePrice(String title) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(linePrice(title)))
            .getText().replace("$", "").trim());
  }

  /**
   * Leaves the cart for the sign-in step.
   *
   * @return the sign-in step, shown for a logged-in user
   */
  @Step("Proceed from the cart to sign-in")
  public CheckoutSignInPage proceedToSignIn() {
    wait.until(ExpectedConditions.elementToBeClickable(PROCEED_TO_SIGN_IN)).click();
    return new CheckoutSignInPage();
  }
}
