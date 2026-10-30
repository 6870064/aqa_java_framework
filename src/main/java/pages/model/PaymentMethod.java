package pages.model;

/**
 * Payment methods of the checkout.
 *
 * <p>The {@link #value()} is what the payment select and the API use; it does not depend on the
 * language. The {@link #displayName()} is the English text the UI shows, e.g. on the invoice page.
 */
public enum PaymentMethod {

  BANK_TRANSFER("bank-transfer", "Bank Transfer"),
  CASH_ON_DELIVERY("cash-on-delivery", "Cash on Delivery"),
  CREDIT_CARD("credit-card", "Credit Card"),
  BUY_NOW_PAY_LATER("buy-now-pay-later", "Buy Now Pay Later"),
  GIFT_CARD("gift-card", "Gift Card");

  private final String value;
  private final String displayName;

  PaymentMethod(String value, String displayName) {
    this.value = value;
    this.displayName = displayName;
  }

  /**
   * @return the value of the select option and of {@code payment_method} in the API
   */
  public String value() {
    return value;
  }

  /**
   * @return the English text the UI shows for the method
   */
  public String displayName() {
    return displayName;
  }

  @Override
  public String toString() {
    return displayName;
  }
}
