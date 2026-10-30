package pages.checkout;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import pages.BasePage;
import pages.model.PaymentMethod;

/**
 * Fourth step of the checkout: the payment method.
 *
 * <p>One button does two things in turn: first it checks the payment ("Check payment"), then, once
 * the check has passed, it confirms the order ("Confirm"). The two steps are two methods.
 */
public class PaymentPage extends BasePage {

  private static final By PAYMENT_METHOD = By.cssSelector("[data-test='payment-method']");
  private static final By PAYMENT_SUCCESS =
      By.cssSelector("[data-test='payment-success-message']");

  /** The check button, which becomes the confirm button after a successful check. */
  private static final By FINISH = By.cssSelector("[data-test='finish']");

  /**
   * Waits until the payment form is shown.
   */
  public PaymentPage() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(PAYMENT_METHOD));
  }

  /**
   * Selects the payment method and waits until the button is enabled.
   *
   * @param paymentMethod method to pay with
   * @return this page, to allow chaining
   */
  @Step("Select the payment method '{paymentMethod}'")
  public PaymentPage selectPaymentMethod(PaymentMethod paymentMethod) {
    new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(PAYMENT_METHOD)))
        .selectByValue(paymentMethod.value());
    wait.until(ExpectedConditions.elementToBeClickable(FINISH));
    return this;
  }

  /**
   * Checks the payment and waits for the success message.
   *
   * @return this page, to allow chaining
   */
  @Step("Check the payment")
  public PaymentPage checkPayment() {
    wait.until(ExpectedConditions.elementToBeClickable(FINISH)).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(PAYMENT_SUCCESS));
    return this;
  }

  /**
   * Confirms the order.
   *
   * @return the confirmation of the placed order
   */
  @Step("Confirm the order")
  public OrderConfirmationPage confirm() {
    wait.until(ExpectedConditions.elementToBeClickable(FINISH)).click();
    return new OrderConfirmationPage();
  }
}
