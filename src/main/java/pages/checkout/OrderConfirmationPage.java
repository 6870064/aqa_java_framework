package pages.checkout;

import io.qameta.allure.Step;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import pages.BasePage;

/**
 * Last step of the checkout: the message that the order was placed, with the number of its invoice.
 */
public class OrderConfirmationPage extends BasePage {

  private static final By ORDER_CONFIRMATION = By.id("order-confirmation");

  /** The invoice number is the only span of the message and has no id of its own. */
  private static final By INVOICE_NUMBER = By.cssSelector("#order-confirmation span");

  /**
   * How long placing the order may take: the API creates the invoice and its items before the
   * confirmation is shown, which on a busy CI runner can take longer than the default wait.
   */
  private static final Duration ORDER_TIMEOUT = Duration.ofSeconds(30);

  /**
   * Waits until the confirmation is shown.
   */
  public OrderConfirmationPage() {
    new WebDriverWait(driver, ORDER_TIMEOUT)
        .until(ExpectedConditions.visibilityOfElementLocated(ORDER_CONFIRMATION));
  }

  /**
   * Reads the whole confirmation message.
   *
   * @return message, e.g. {@code Thanks for your order! Your invoice number is INV-2026000359.}
   */
  @Step("Read the order confirmation")
  public String getMessage() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(ORDER_CONFIRMATION)).getText();
  }

  /**
   * Reads the number of the invoice of the order.
   *
   * @return invoice number, e.g. {@code INV-2026000359}
   */
  @Step("Read the invoice number of the order")
  public String getInvoiceNumber() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(INVOICE_NUMBER)).getText();
  }
}
