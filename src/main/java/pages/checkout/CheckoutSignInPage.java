package pages.checkout;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.BasePage;

/**
 * Second step of the checkout, as a logged-in user sees it: a greeting that says the user is
 * already logged in and a button to go on. A guest sees a login form here instead, which this page
 * object does not describe.
 */
public class CheckoutSignInPage extends BasePage {

  private static final By LOGGED_IN_GREETING = By.xpath(
      "//app-login//p[contains(normalize-space(), 'you are already logged in')]");

  private static final By PROCEED_TO_BILLING_ADDRESS = By.cssSelector("[data-test='proceed-2']");

  /**
   * Waits until the greeting for a logged-in user is shown, which also confirms that the session
   * is established.
   */
  public CheckoutSignInPage() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(LOGGED_IN_GREETING));
  }

  /**
   * Leaves the sign-in step for the billing address.
   *
   * @return the billing address step
   */
  @Step("Proceed from sign-in to the billing address")
  public BillingAddressPage proceedToBillingAddress() {
    wait.until(ExpectedConditions.elementToBeClickable(PROCEED_TO_BILLING_ADDRESS)).click();
    return new BillingAddressPage();
  }
}
