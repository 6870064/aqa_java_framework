package api.payment;

import api.base.BaseApiTest;
import api.client.PaymentClient;
import api.model.requests.PaymentRequest;
import helpers.PaymentFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of {@code POST /payment/check}, the public check of payment details that the checkout runs
 * before an invoice is created. Nothing is stored, so the tests leave no data behind.
 *
 * <p>Known stand defect: a payment method that is unknown or missing is answered with 200 "Payment
 * was successful" instead of a validation error. The test that expects the correct behaviour is
 * {@link Disabled} with the bug named; enable it when the stand is fixed.
 */
public class PaymentCheckTest extends BaseApiTest {

  private final PaymentClient payments = new PaymentClient(SPEC);

  /**
   * Valid details of every payment method are accepted.
   *
   * @param caseName what is checked, shown in the test name
   * @param payment  a valid payment
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("validPayments")
  @DisplayName("POST /payment/check returns 200 for valid payment details")
  @Description("""
      1. Take a valid payment of one method (the case under test).
      2. Send POST /payment/check.
      3. Verify the response status is 200 and the message is "Payment was successful".
      """)
  void checkAcceptsValidPaymentTest(String caseName, PaymentRequest payment) {
    Response response = payments.check(payment);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Payment was successful");
  }

  static Stream<Arguments> validPayments() {
    return Stream.of(
        Arguments.of("credit card", PaymentFactory.creditCard()),
        Arguments.of("credit card with a 4-digit cvv", PaymentFactory.creditCard().withDetail("cvv", "1234")),
        Arguments.of("bank transfer", PaymentFactory.bankTransfer()),
        Arguments.of("cash on delivery", PaymentFactory.cashOnDelivery()),
        Arguments.of("buy now pay later", PaymentFactory.buyNowPayLater()),
        Arguments.of("gift card", PaymentFactory.giftCard()));
  }

  /**
   * Invalid details are refused with 422; the error names exactly the fields that are wrong, in the
   * form {@code payment_details.<field>}.
   *
   * @param caseName what is wrong with the payment, shown in the test name
   * @param payment  the invalid payment
   * @param fields   the detail fields the error must name
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidPayments")
  @DisplayName("POST /payment/check returns 422 for invalid payment details")
  @Description("""
      1. Take a valid payment and make its details invalid (the case under test).
      2. Send POST /payment/check.
      3. Verify the response status is 422.
      4. Verify 'errors' has exactly the keys payment_details.<field> of the wrong fields, each
         with a message.
      """)
  void checkRejectsInvalidPaymentTest(String caseName, PaymentRequest payment, String[] fields) {
    Response response = payments.check(payment);

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("errors"))
        .containsOnlyKeys(Stream.of(fields).map(field -> "payment_details." + field).toList());
  }

  static Stream<Arguments> invalidPayments() {
    PaymentRequest card = PaymentFactory.creditCard();
    PaymentRequest bank = PaymentFactory.bankTransfer();
    PaymentRequest later = PaymentFactory.buyNowPayLater();
    PaymentRequest gift = PaymentFactory.giftCard();
    return Stream.of(
        invalid("card number without dashes",
            card.withDetail("credit_card_number", "1111111111111111"), "credit_card_number"),
        invalid("card expired", card.withDetail("expiration_date", "01/2020"), "expiration_date"),
        invalid("card expiry in another format",
            card.withDetail("expiration_date", "2030-12"), "expiration_date"),
        invalid("card cvv has 2 digits", card.withDetail("cvv", "12"), "cvv"),
        invalid("card holder name has a digit",
            card.withDetail("card_holder_name", "John 2"), "card_holder_name"),
        invalid("card details are empty", card.withDetails(Map.of()),
            "credit_card_number", "expiration_date", "cvv", "card_holder_name"),
        invalid("bank name has a digit", bank.withDetail("bank_name", "Bank 1"), "bank_name"),
        invalid("account number has letters",
            bank.withDetail("account_number", "12ab"), "account_number"),
        invalid("bank details are empty", bank.withDetails(Map.of()),
            "bank_name", "account_name", "account_number"),
        invalid("installments are not a number",
            later.withDetail("monthly_installments", "abc"), "monthly_installments"),
        invalid("installments are missing",
            later.withoutDetail("monthly_installments"), "monthly_installments"),
        invalid("gift card number is too short",
            gift.withDetail("gift_card_number", "ABCD1234"), "gift_card_number"),
        invalid("gift card code is too short", gift.withDetail("validation_code", "AB1"),
            "validation_code"),
        invalid("gift card details are empty", gift.withDetails(Map.of()),
            "gift_card_number", "validation_code"));
  }

  /**
   * A payment method that does not exist should be refused; the stand accepts it.
   *
   * @param caseName what is wrong with the method, shown in the test name
   * @param method   the payment method, {@code null} for none
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidMethods")
  @Disabled("BUG: POST /payment/check accepts an unknown or missing payment method with 200")
  @DisplayName("POST /payment/check returns a client error for an unknown payment method")
  @Description("""
      1. Send POST /payment/check with a payment method that does not exist or none at all (the
         case under test).
      2. Verify the response status is a client error (4xx).
      """)
  void checkRejectsUnknownMethodTest(String caseName, String method) {
    Response response = payments.check(PaymentFactory.cashOnDelivery().withMethod(method));

    assertThat(response.statusCode()).isBetween(400, 499);
  }

  static Stream<Arguments> invalidMethods() {
    return Stream.of(
        Arguments.of("method does not exist", "bitcoin"),
        Arguments.of("method is missing", null));
  }

  private static Arguments invalid(String caseName, PaymentRequest payment, String... fields) {
    return Arguments.of(caseName, payment, fields);
  }
}
