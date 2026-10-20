package api.model.requests;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashMap;
import java.util.Map;

/**
 * Payment part of a request: the body of {@code POST /payment/check} and the payment fields of
 * {@code POST /invoices}. The details depend on the method: card number, expiry and so on for a
 * credit card; bank, account name and number for a transfer; the number of installments for
 * buy-now-pay-later; number and code for a gift card; none for cash on delivery (an empty list is
 * sent then). Build valid ones with {@code PaymentFactory}.
 *
 * @param paymentMethod  {@code bank-transfer}, {@code cash-on-delivery}, {@code credit-card},
 *                       {@code buy-now-pay-later} or {@code gift-card}
 * @param paymentDetails fields of the method; a {@code null} value is sent as {@code null}
 */
public record PaymentRequest(
    @JsonProperty("payment_method") String paymentMethod,
    @JsonProperty("payment_details") Object paymentDetails) {

  /**
   * @param method new payment method
   * @return a copy of this request with only the method replaced
   */
  public PaymentRequest withMethod(String method) {
    return new PaymentRequest(method, paymentDetails);
  }

  /**
   * @param details new details, may be {@code null}
   * @return a copy of this request with only the details replaced
   */
  public PaymentRequest withDetails(Object details) {
    return new PaymentRequest(paymentMethod, details);
  }

  /**
   * @param field detail field name, for example {@code cvv}
   * @param value new value, may be {@code null} (then it is sent as {@code null})
   * @return a copy of this request where only that detail is replaced
   */
  public PaymentRequest withDetail(String field, Object value) {
    Map<String, Object> copy = new HashMap<>(details());
    copy.put(field, value);
    return withDetails(copy);
  }

  /**
   * @param field detail field name, for example {@code cvv}
   * @return a copy of this request where that detail is left out
   */
  public PaymentRequest withoutDetail(String field) {
    Map<String, Object> copy = new HashMap<>(details());
    copy.remove(field);
    return withDetails(copy);
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> details() {
    return paymentDetails instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
  }
}
