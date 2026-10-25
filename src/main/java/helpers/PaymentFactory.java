package helpers;

import api.model.requests.PaymentRequest;
import io.qameta.allure.Step;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Creates valid {@link PaymentRequest}s for each payment method of the Toolshop API. Invalid
 * requests are built from them by replacing or removing one detail.
 */
public final class PaymentFactory {

  /** Format of the card expiry date the API expects, {@code MM/yyyy}. */
  private static final DateTimeFormatter EXPIRY = DateTimeFormatter.ofPattern("MM/yyyy");

  private PaymentFactory() {
  }

  /**
   * @return a credit card payment that expires in two years
   */
  @Step("Build a credit card payment")
  public static PaymentRequest creditCard() {
    return new PaymentRequest("credit-card", Map.of(
        "credit_card_number", "1111-1111-1111-1111",
        "expiration_date", YearMonth.now().plusYears(2).format(EXPIRY),
        "cvv", "123",
        "card_holder_name", "John Doe"));
  }

  /**
   * @return a bank transfer payment
   */
  @Step("Build a bank transfer payment")
  public static PaymentRequest bankTransfer() {
    return new PaymentRequest("bank-transfer", Map.of(
        "bank_name", "Test Bank",
        "account_name", "John Doe",
        "account_number", "123456789"));
  }

  /**
   * @return a cash on delivery payment; it has no details, an empty list is sent
   */
  @Step("Build a cash-on-delivery payment")
  public static PaymentRequest cashOnDelivery() {
    return new PaymentRequest("cash-on-delivery", List.of());
  }

  /**
   * @return a buy-now-pay-later payment with 6 monthly installments
   */
  @Step("Build a buy-now-pay-later payment")
  public static PaymentRequest buyNowPayLater() {
    return new PaymentRequest("buy-now-pay-later", Map.of("monthly_installments", 6));
  }

  /**
   * @return a gift card payment: 16 letters or digits and a code of 4
   */
  @Step("Build a gift card payment")
  public static PaymentRequest giftCard() {
    return new PaymentRequest("gift-card", Map.of(
        "gift_card_number", "ABCD1234EFGH5678",
        "validation_code", "AB12"));
  }
}
