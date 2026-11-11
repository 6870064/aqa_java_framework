package api.invoices;

import api.model.requests.InvoicePatchRequest;
import api.model.requests.InvoiceRequest;
import api.model.requests.InvoiceStatusRequest;
import api.model.requests.PaymentRequest;
import api.model.responses.InvoicePage;
import api.model.responses.InvoiceResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import helpers.InvoiceRequestFactory;
import helpers.PaymentFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static helpers.InvoiceRequestFactory.MAX_CITY_LENGTH;
import static helpers.InvoiceRequestFactory.MAX_STREET_LENGTH;
import static helpers.InvoiceRequestFactory.ofLength;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the write endpoints of {@code /invoices}: creating an invoice ({@code POST}, also as a
 * guest), replacing and changing it ({@code PUT}, {@code PATCH}, buyer only) and setting its order
 * status.
 *
 * <p>An invoice cannot be deleted, so every invoice a test creates stays on the stand, with the
 * shared buyers and products of {@link InvoiceFixtures}; carts are deleted after the test. Requests
 * that fail validation create nothing.
 *
 * <p>Known stand defects: {@code PUT} lets the buyer overwrite the total, the number and the owner;
 * {@code PATCH} does not check the city against the postal code; the card, bank and installment
 * details are not validated when the invoice is created, and empty ones give 500; an unknown cart
 * answers 404 but leaves an empty invoice behind; and any logged-in user may set the status of any
 * invoice. The tests that expect the correct behaviour are {@link Disabled} with the bug named;
 * enable them when the stand is fixed.
 */
public class InvoicesWriteTest extends BaseInvoicesTest {

  private static final String NOT_FOUND = "Requested item not found";

  // ---------------------------------------------------------------- POST /invoices

  /**
   * An invoice is created for a cart: the answer has the totals and the number, and the invoice can
   * be read back with its line and payment.
   */
  @Test
  @DisplayName("POST /invoices returns 201 and the created invoice")
  @Description("""
      1. Create a cart with two regular items (price 20 each).
      2. Build a valid invoice request for the cart, paid cash on delivery.
      3. Send POST /invoices with the buyer's token.
      4. Verify the response status is 201.
      5. Verify the body: the buyer as user_id, an invoice number "INV-...", the billing address of
         the request, subtotal and total 40, and no discounts.
      6. Read the invoice with GET /invoices/{id}: status AWAITING_FULFILLMENT and one line with the
         product, quantity 2 and price 20.
      """)
  void createInvoiceReturnsCreatedInvoiceTest() {
    InvoiceRequest request = validRequest(cartWithProduct(2));

    Response response = invoices.create(request, tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("create an invoice").isEqualTo(201);
    InvoiceResponse created = response.as(InvoiceResponse.class);
    assertAll(
        () -> assertThat(created.id()).as("id of the created invoice").isNotBlank(),
        () -> assertThat(created.userId())
            .as("buyer of the invoice")
            .isEqualTo(fixtures().buyer().id()),
        () -> assertThat(created.invoiceNumber()).as("invoice number").matches("INV-\\d+"),
        () -> assertThat(created.billingStreet())
            .as("billing street")
            .isEqualTo(request.billingStreet()),
        () -> assertThat(created.billingCity())
            .as("billing city")
            .isEqualTo(request.billingCity()),
        () -> assertThat(created.billingState())
            .as("billing state")
            .isEqualTo(request.billingState()),
        () -> assertThat(created.billingCountry()).as("billing country")
            .isEqualTo(request.billingCountry()),
        () -> assertThat(created.billingPostalCode()).as("billing postal code")
            .isEqualTo(request.billingPostalCode()),
        () -> assertThat(created.subtotal()).as("invoice subtotal").isEqualTo(40.0),
        () -> assertThat(created.total()).as("invoice total").isEqualTo(40.0),
        () -> assertThat(created.additionalDiscountAmount()).as("cart discount amount").isZero(),
        () -> assertThat(created.ecoDiscountAmount()).as("eco discount amount").isZero());

    InvoiceResponse read = readAsAdmin(created.id());
    assertAll(
        () -> assertThat(read.status()).as("invoice status").isEqualTo("AWAITING_FULFILLMENT"),
        () -> assertThat(read.invoicelines())
            .as("invoice lines")
            .singleElement()
            .satisfies(line -> {
              assertThat(line.productId())
                  .as("product of the line")
                  .isEqualTo(fixtures().product().id());
              assertThat(line.quantity()).as("quantity of the line").isEqualTo(2);
              assertThat(line.unitPrice()).as("unit price of the line")
                  .isEqualTo(InvoiceFixtures.PRODUCT_PRICE);
            }));
  }

  /**
   * Every payment method is accepted and stored with its details.
   *
   * @param caseName what is paid with, shown in the test name
   * @param payment  a valid payment of one method
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("validPayments")
  @DisplayName("POST /invoices returns 201 and stores the payment method and its details")
  @Description("""
      1. Create a cart and build a valid invoice request with a payment of one method (the case
         under test).
      2. Send POST /invoices with the buyer's token and verify the status is 201.
      3. Read the invoice with GET /invoices/{id}.
      4. Verify the payment method equals the sent one and every detail equals the sent value (a
         cash-on-delivery payment has empty details).
      """)
  void createInvoiceStoresPaymentTest(String caseName, PaymentRequest payment) {
    InvoiceRequest request = validRequest(cartWithProduct(1)).withPayment(payment);

    Response response = invoices.create(request, tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("create an invoice paid by %s", caseName)
        .isEqualTo(201);
    InvoiceResponse read = readAsAdmin(response.as(InvoiceResponse.class).id());
    assertThat(read.payment().paymentMethod()).as("payment method")
        .isEqualTo(payment.paymentMethod());
    if (payment.paymentDetails() instanceof Map<?, ?> sent) {
      Map<?, ?> stored = (Map<?, ?>) read.payment().paymentDetails();
      sent.forEach((field, value) ->
          assertThat(String.valueOf(stored.get(field))).as(String.valueOf(field))
              .isEqualTo(String.valueOf(value)));
    } else {
      assertThat(read.payment().paymentDetails()).as("payment details").isEqualTo(List.of());
    }
  }

  static Stream<Arguments> validPayments() {
    return Stream.of(
        Arguments.of("cash on delivery", PaymentFactory.cashOnDelivery()),
        Arguments.of("credit card", PaymentFactory.creditCard()),
        Arguments.of("bank transfer", PaymentFactory.bankTransfer()),
        Arguments.of("buy now pay later", PaymentFactory.buyNowPayLater()),
        Arguments.of("gift card", PaymentFactory.giftCard()));
  }

  /**
   * A rental item together with a regular one gives the cart discount of 15 percent, which the
   * invoice applies to the total.
   */
  @Test
  @DisplayName("POST /invoices applies the cart discount of a rental plus a regular item")
  @Description("""
      1. Create a cart with one regular item (price 20) and one rental item (price 10).
      2. Send POST /invoices for the cart with the buyer's token.
      3. Verify the response status is 201.
      4. Verify subtotal 30, discount 15 percent which is 4.5, eco discount 0 and total 25.5.
      """)
  void createInvoiceAppliesCartDiscountTest() {
    String cartId = cartWithRentalAndRegularProduct();

    Response response = invoices.create(validRequest(cartId), tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("create an invoice with a cart discount")
        .isEqualTo(201);
    InvoiceResponse created = response.as(InvoiceResponse.class);
    assertAll(
        () -> assertThat(created.subtotal()).as("invoice subtotal").isEqualTo(30.0),
        () -> assertThat(created.additionalDiscountPercentage()).as("cart discount percentage")
            .isEqualTo(15.0),
        () -> assertThat(created.additionalDiscountAmount())
            .as("cart discount amount")
            .isEqualTo(4.5),
        () -> assertThat(created.ecoDiscountAmount()).as("eco discount amount").isZero(),
        () -> assertThat(created.total()).as("invoice total").isEqualTo(25.5));
  }

  /**
   * Invalid invoice data is rejected with 422; the error body names exactly the offending fields.
   * The billing city, state and postal code are also checked against the postal code lookup, and a
   * mismatch is reported on {@code billing_country}.
   *
   * @param caseName what is wrong with the request, shown in the test name
   * @param change   turns a valid request into the invalid one
   * @param keys     the keys the error body must have
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidInvoices")
  @DisplayName("POST /invoices returns 422 for invalid data")
  @Description("""
      1. Create a cart and build a valid invoice request for it, then make one field invalid (the
         case under test).
      2. Send POST /invoices with the buyer's token.
      3. Verify the response status is 422.
      4. Verify the error body has exactly the expected keys, each with at least one message.
      """)
  void createInvoiceWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<InvoiceRequest> change, String[] keys) {
    InvoiceRequest request = change.apply(validRequest(cartWithProduct(1)));

    Response response = invoices.create(request, tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("create an invoice with invalid data (%s)", caseName)
        .isEqualTo(422);
    Map<String, Object> errors = response.jsonPath().getMap("$");
    assertAll(
        () -> assertThat(errors).as("fields with errors").containsOnlyKeys(keys),
        () -> assertThat(errors.values()).as("error messages").allSatisfy(messages ->
            assertThat((List<?>) messages).as("messages of one field").isNotEmpty()));
  }

  static Stream<Arguments> invalidInvoices() {
    return Stream.of(
        invalid("payment method is null", r -> r.withPaymentMethod(null), "payment_method"),
        invalid("payment method does not exist", r -> r.withPaymentMethod("bitcoin"),
            "payment_method"),
        invalid("street is null", r -> r.withBillingStreet(null), "billing_street"),
        invalid("street has 71 characters",
            r -> r.withBillingStreet(ofLength(MAX_STREET_LENGTH + 1)), "billing_street"),
        invalid("street has a subscript character", r -> r.withBillingStreet("H₂O"),
            "billing_street"),
        invalid("city is null", r -> r.withBillingCity(null), "billing_city"),
        invalid("city has 41 characters", r -> r.withBillingCity(ofLength(MAX_CITY_LENGTH + 1)),
            "billing_city", "billing_country"),
        invalid("country is null", r -> r.withBillingCountry(null), "billing_country"),
        invalid("cart_id is null", r -> r.withCartId(null), "cart_id"),
        invalid("city does not belong to the postal code", r -> r.withBillingCity("Berlin"),
            "billing_country"),
        invalid("state does not belong to the postal code", r -> r.withBillingState("Bavaria"),
            "billing_country"),
        invalid("postal code has the format of another country",
            r -> r.withBillingPostalCode("1011AB"), "billing_country"),
        invalid("gift card details are wrong",
            r -> r.withPayment(PaymentFactory.giftCard()
                .withDetail("gift_card_number", "short").withDetail("validation_code", "x")),
            "payment_details.gift_card_number", "payment_details.validation_code"));
  }

  /**
   * Creating an invoice needs a token.
   */
  @Test
  @DisplayName("POST /invoices returns 401 without a token")
  @Description("""
      1. Create a cart and build a valid invoice request for it.
      2. Send POST /invoices without a token.
      3. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void createInvoiceWithoutTokenReturns401Test() {
    Response response = invoices.create(validRequest(cartWithProduct(1)), null);

    assertThat(response.statusCode()).as("create an invoice without a token").isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo("Unauthorized");
  }

  /**
   * An unknown cart gives 404 and nothing should be stored; the stand leaves an empty invoice of the
   * buyer behind.
   */
  @Test
  @Disabled("BUG: POST /invoices with an unknown cart_id returns 404 but stores an empty invoice")
  @DisplayName("POST /invoices returns 404 for an unknown cart and creates no invoice")
  @Description("""
      1. Request GET /invoices with the buyer's token and remember the total.
      2. Send POST /invoices with a cart_id that does not exist and the buyer's token.
      3. Verify the response status is 404.
      4. Request GET /invoices again and verify the total did not change.
      """)
  void createInvoiceForUnknownCartStoresNothingTest() {
    String token = tokenOf(fixtures().buyer());
    int before = invoices.getInvoices(Map.of(), token).as(InvoicePage.class).total();

    Response response = invoices.create(validRequest("no-such-cart"), token);

    assertAll(
        () -> assertThat(response.statusCode()).as("create an invoice for an unknown cart")
            .isEqualTo(404),
        () -> assertThat(invoices.getInvoices(Map.of(), token).as(InvoicePage.class).total())
            .as("total of invoices after the rejected request")
            .isEqualTo(before));
  }

  /**
   * Card, bank and installment details should be checked like {@code POST /payment/check} does;
   * the stand stores wrong ones (201) and fails on empty ones (500).
   *
   * @param caseName what is wrong with the payment, shown in the test name
   * @param payment  the invalid payment
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidPayments")
  @Disabled("BUG: POST /invoices does not validate card, bank and installment details (201 or 500)")
  @DisplayName("POST /invoices returns 422 for invalid card, bank and installment details")
  @Description("""
      1. Create a cart and build a valid invoice request, then give it invalid payment details (the
         case under test).
      2. Send POST /invoices with the buyer's token.
      3. Verify the response status is 422.
      """)
  void createInvoiceWithInvalidPaymentDetailsReturns422Test(String caseName, PaymentRequest payment) {
    InvoiceRequest request = validRequest(cartWithProduct(1)).withPayment(payment);

    Response response = invoices.create(request, tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("create an invoice with invalid payment (%s)", caseName)
        .isEqualTo(422);
  }

  static Stream<Arguments> invalidPayments() {
    return Stream.of(
        Arguments.of("card number is not a card number",
            PaymentFactory.creditCard().withDetail("credit_card_number", "x")),
        Arguments.of("card details are empty", PaymentFactory.creditCard().withDetails(Map.of())),
        Arguments.of("bank details are empty", PaymentFactory.bankTransfer().withDetails(Map.of())),
        Arguments.of("installments are empty", PaymentFactory.buyNowPayLater().withDetails(Map.of())));
  }

  // ---------------------------------------------------------------- POST /invoices/guest

  /**
   * A guest buys without an account: the invoice has no user and only an admin can read it.
   */
  @Test
  @DisplayName("POST /invoices/guest returns 201 and an invoice without a user")
  @Description("""
      1. Create a cart with two regular items and build a valid guest invoice request.
      2. Send POST /invoices/guest without a token.
      3. Verify the response status is 201, there is no user_id, subtotal and total are 40.
      4. Read the invoice with the admin token and verify it has no user and one line.
      5. Request it with the token of a buyer and verify the status is 404.
      """)
  void createGuestInvoiceTest() {
    InvoiceRequest request = InvoiceRequestFactory.validGuest(cartWithProduct(2),
        fixtures().address());

    Response response = invoices.createGuest(request);

    assertThat(response.statusCode()).as("create a guest invoice").isEqualTo(201);
    InvoiceResponse created = response.as(InvoiceResponse.class);
    assertAll(
        () -> assertThat(created.userId()).as("user of the created invoice").isNull(),
        () -> assertThat(created.subtotal()).as("invoice subtotal").isEqualTo(40.0),
        () -> assertThat(created.total()).as("invoice total").isEqualTo(40.0));
    InvoiceResponse read = readAsAdmin(created.id());
    assertAll(
        () -> assertThat(read.userId()).as("user of the read invoice").isNull(),
        () -> assertThat(read.invoicelines()).as("invoice lines").hasSize(1),
        () -> assertThat(
                invoices.getInvoice(created.id(), tokenOf(fixtures().buyer())).statusCode())
            .as("get the guest invoice as a buyer")
            .isEqualTo(404));
  }

  /**
   * A guest invoice needs the guest's name and email, besides what a normal invoice needs.
   *
   * @param caseName what is wrong with the request, shown in the test name
   * @param change   turns a valid guest request into the invalid one
   * @param keys     the fields expected in {@code errors}
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidGuestInvoices")
  @DisplayName("POST /invoices/guest returns 422 for invalid data")
  @Description("""
      1. Create a cart and build a valid guest invoice request, then make one field invalid or
         leave it out (the case under test).
      2. Send POST /invoices/guest.
      3. Verify the response status is 422.
      4. Verify 'errors' has exactly the expected keys, each with at least one message.
      """)
  void createGuestInvoiceWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<InvoiceRequest> change, String[] keys) {
    InvoiceRequest request = change.apply(
        InvoiceRequestFactory.validGuest(cartWithProduct(1), fixtures().address()));

    Response response = invoices.createGuest(request);

    assertThat(response.statusCode()).as("create a guest invoice with invalid data (%s)", caseName)
        .isEqualTo(422);
    Map<String, Object> errors = response.jsonPath().getMap("errors");
    assertAll(
        () -> assertThat(errors).as("fields with errors").containsOnlyKeys(keys),
        () -> assertThat(errors.values()).as("error messages").allSatisfy(messages ->
            assertThat((List<?>) messages).as("messages of one field").isNotEmpty()));
  }

  static Stream<Arguments> invalidGuestInvoices() {
    return Stream.of(
        invalid("guest email is missing", r -> r.withGuestEmail(null), "guest_email"),
        invalid("guest email is not an email", r -> r.withGuestEmail("not-an-email"),
            "guest_email"),
        invalid("guest first name is missing", r -> r.withGuestFirstName(null),
            "guest_first_name"),
        invalid("guest last name is missing", r -> r.withGuestLastName(null), "guest_last_name"),
        invalid("cart_id is null", r -> r.withCartId(null), "cart_id"),
        invalid("payment method does not exist", r -> r.withPaymentMethod("bitcoin"),
            "payment_method"),
        invalid("street has 71 characters",
            r -> r.withBillingStreet(ofLength(MAX_STREET_LENGTH + 1)), "billing_street"));
  }

  // ---------------------------------------------------------------- PUT /invoices/{id}

  /**
   * The buyer replaces the billing address; the rest of the invoice stays.
   */
  @Test
  @DisplayName("PUT /invoices/{id} returns 200 and replaces the billing address")
  @Description("""
      1. Create an invoice of two regular items for the buyer.
      2. Send PUT /invoices/{id} with the buyer's token, a valid request with a new street.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the invoice and verify the new street, while number, status and total are unchanged.
      """)
  void updateInvoiceReplacesBillingAddressTest() {
    InvoiceResponse created = createBuyerInvoice();
    InvoiceRequest changed = validRequest(cartWithProduct(1));

    Response response = invoices.update(created.id(), changed, tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("replace the invoice").isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).as("'success' flag").isTrue();
    InvoiceResponse read = readAsAdmin(created.id());
    assertAll(
        () -> assertThat(read.billingStreet()).as("billing street after the replace")
            .isEqualTo(changed.billingStreet()),
        () -> assertThat(read.invoiceNumber()).as("invoice number (unchanged)")
            .isEqualTo(created.invoiceNumber()),
        () -> assertThat(read.status())
            .as("invoice status (unchanged)")
            .isEqualTo("AWAITING_FULFILLMENT"),
        () -> assertThat(read.total()).as("invoice total (unchanged)").isEqualTo(40.0));
  }

  /**
   * Invalid data is rejected with 422 and the invoice keeps its address.
   *
   * @param caseName what is wrong with the request, shown in the test name
   * @param change   turns a valid request into the invalid one
   * @param keys     the keys the error body must have
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidUpdates")
  @DisplayName("PUT /invoices/{id} returns 422 for invalid data")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PUT /invoices/{id} with the buyer's token and one invalid field (the case under
         test).
      3. Verify the response status is 422 and the error body has exactly the expected keys.
      4. Read the invoice and verify its street did not change.
      """)
  void updateInvoiceWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<InvoiceRequest> change, String[] keys) {
    InvoiceResponse created = createBuyerInvoice();
    InvoiceRequest request = change.apply(validRequest(cartWithProduct(1)));

    Response response = invoices.update(created.id(), request, tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("replace the invoice with invalid data (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$"))
            .as("fields with errors")
            .containsOnlyKeys(keys),
        () -> assertThat(readAsAdmin(created.id()).billingStreet())
            .as("billing street after the rejected replace")
            .isEqualTo(created.billingStreet()));
  }

  static Stream<Arguments> invalidUpdates() {
    return Stream.of(
        invalid("street has 71 characters",
            r -> r.withBillingStreet(ofLength(MAX_STREET_LENGTH + 1)), "billing_street"),
        invalid("city does not belong to the postal code", r -> r.withBillingCity("Berlin"),
            "billing_country"),
        invalid("payment method is null", r -> r.withPaymentMethod(null), "payment_method"));
  }

  /**
   * Only the buyer may replace an invoice: the admin and other users get 404, as if it did not
   * exist.
   *
   * @param who whose token is used: {@code other user} or {@code admin}
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("peopleWhoAreNotTheBuyer")
  @DisplayName("PUT /invoices/{id} returns 404 for a user who is not the buyer")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PUT /invoices/{id} with a new street and the token of another user or of the admin
         (the case under test).
      3. Verify the response status is 404 and the message is "Requested item not found".
      4. Read the invoice and verify its street did not change.
      """)
  void updateInvoiceOfAnotherUserReturns404Test(String who) {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.update(created.id(), validRequest(cartWithProduct(1)),
        tokenOfNonBuyer(who));

    assertThat(response.statusCode()).as("replace the invoice as %s", who).isEqualTo(404);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).as("error message")
            .isEqualTo(NOT_FOUND),
        () -> assertThat(readAsAdmin(created.id()).billingStreet())
            .as("billing street after the rejected replace")
            .isEqualTo(created.billingStreet()));
  }

  static Stream<Arguments> peopleWhoAreNotTheBuyer() {
    return Stream.of(Arguments.of("other user"), Arguments.of("admin"));
  }

  /**
   * An id that no invoice has is answered with 404; a request without a token with 401.
   */
  @Test
  @DisplayName("PUT /invoices/{id} returns 404 for an unknown id and 401 without a token")
  @Description("""
      1. Send PUT /invoices/<id that does not exist> with a valid request and the buyer's token.
      2. Verify the response status is 404 and the message is "Requested item not found".
      3. Create an invoice and send PUT /invoices/{id} without a token.
      4. Verify the response status is 401.
      """)
  void updateUnknownInvoiceReturns404AndWithoutTokenReturns401Test() {
    InvoiceRequest request = validRequest(cartWithProduct(1));
    InvoiceResponse created = createBuyerInvoice();

    Response unknown = invoices.update("no-such-invoice", request, tokenOf(fixtures().buyer()));
    Response anonymous = invoices.update(created.id(), request, null);

    assertThat(unknown.statusCode()).as("replace an unknown invoice").isEqualTo(404);
    assertAll(
        () -> assertThat(unknown.jsonPath().getString("message")).as("error message")
            .isEqualTo(NOT_FOUND),
        () -> assertThat(anonymous.statusCode()).as("replace the invoice without a token")
            .isEqualTo(401));
  }

  /**
   * The buyer must not be able to change the total, the number or the owner of an invoice by adding
   * those fields to the body; the stand takes them over.
   */
  @Test
  @Disabled("BUG: PUT /invoices/{id} lets the buyer overwrite total, invoice_number and user_id")
  @DisplayName("PUT /invoices/{id} ignores total, invoice_number and user_id in the body")
  @Description("""
      1. Create an invoice of two regular items (total 40) for the buyer.
      2. Send PUT /invoices/{id} with the buyer's token and a valid body that also holds total 1,
         invoice_number INV-HACKED and the id of another user as user_id.
      3. Read the invoice with the admin token.
      4. Verify the total is still 40, the number and the owner are unchanged.
      """)
  void updateInvoiceIgnoresProtectedFieldsTest() {
    InvoiceResponse created = createBuyerInvoice();
    Map<String, Object> body = new ObjectMapper().convertValue(
        validRequest(cartWithProduct(1)), new TypeReference<>() { });
    body.put("total", 1.0);
    body.put("invoice_number", "INV-HACKED");
    body.put("user_id", fixtures().other().id());

    invoices.update(created.id(), body, tokenOf(fixtures().buyer()));

    InvoiceResponse read = readAsAdmin(created.id());
    assertAll(
        () -> assertThat(read.total()).as("invoice total").isEqualTo(40.0),
        () -> assertThat(read.invoiceNumber())
            .as("invoice number")
            .isEqualTo(created.invoiceNumber()),
        () -> assertThat(read.userId())
            .as("buyer of the invoice")
            .isEqualTo(fixtures().buyer().id()));
  }

  // ---------------------------------------------------------------- PATCH /invoices/{id}

  /**
   * A partial update changes the street and leaves the rest as it was.
   */
  @Test
  @DisplayName("PATCH /invoices/{id} changes only the street")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PATCH /invoices/{id} with the buyer's token and only a new street.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the invoice and verify the new street, while city, postal code, status and total are
         unchanged.
      """)
  void patchChangesOnlyStreetTest() {
    InvoiceResponse created = createBuyerInvoice();
    String newStreet = "AQA " + InvoiceRequestFactory.uniqueWord() + " street";

    Response response = invoices.patch(created.id(), InvoicePatchRequest.ofStreet(newStreet),
        tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("patch the street").isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).as("'success' flag").isTrue();
    InvoiceResponse read = readAsAdmin(created.id());
    assertAll(
        () -> assertThat(read.billingStreet())
            .as("billing street after the patch")
            .isEqualTo(newStreet),
        () -> assertThat(read.billingCity()).as("billing city (unchanged)")
            .isEqualTo(created.billingCity()),
        () -> assertThat(read.billingPostalCode()).as("billing postal code (unchanged)")
            .isEqualTo(created.billingPostalCode()),
        () -> assertThat(read.status())
            .as("invoice status (unchanged)")
            .isEqualTo("AWAITING_FULFILLMENT"),
        () -> assertThat(read.total()).as("invoice total (unchanged)").isEqualTo(40.0));
  }

  /**
   * The invoice date can be changed to another day.
   */
  @Test
  @DisplayName("PATCH /invoices/{id} changes the invoice date")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PATCH /invoices/{id} with the buyer's token and the date 2026-01-02.
      3. Verify the response status is 200.
      4. Read the invoice and verify the invoice date is the 2nd of January 2026.
      """)
  void patchChangesInvoiceDateTest() {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.patch(created.id(), InvoicePatchRequest.ofInvoiceDate("2026-01-02"),
        tokenOf(fixtures().buyer()));

    assertAll(
        () -> assertThat(response.statusCode()).as("patch the invoice date").isEqualTo(200),
        () -> assertThat(readAsAdmin(created.id()).invoiceDate())
            .as("invoice date after the patch")
            .startsWith("2026-01-02"));
  }

  /**
   * Invalid values are rejected with 422 and the invoice keeps its data.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param changes    the invalid partial update
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidPatches")
  @DisplayName("PATCH /invoices/{id} returns 422 for invalid data")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PATCH /invoices/{id} with the buyer's token and one invalid value (the case under
         test).
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key, the invalid field, with at least one message.
      5. Read the invoice and verify its street, city and date did not change.
      """)
  void patchWithInvalidDataReturns422Test(
      String caseName, InvoicePatchRequest changes, String errorField) {
    InvoiceResponse created = createBuyerInvoice();
    InvoiceResponse before = readAsAdmin(created.id());

    Response response = invoices.patch(created.id(), changes, tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("patch the invoice with invalid data (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField))
            .as("error messages of '%s'", errorField).isNotEmpty());
    InvoiceResponse after = readAsAdmin(created.id());
    assertAll(
        () -> assertThat(after.billingStreet()).as("billing street after the rejected patch")
            .isEqualTo(before.billingStreet()),
        () -> assertThat(after.billingCity()).as("billing city after the rejected patch")
            .isEqualTo(before.billingCity()),
        () -> assertThat(after.invoiceDate()).as("invoice date after the rejected patch")
            .isEqualTo(before.invoiceDate()));
  }

  static Stream<Arguments> invalidPatches() {
    return Stream.of(
        Arguments.of("street has 71 characters",
            InvoicePatchRequest.ofStreet(ofLength(MAX_STREET_LENGTH + 1)), "billing_street"),
        Arguments.of("street has a subscript character",
            InvoicePatchRequest.ofStreet("H₂O"), "billing_street"),
        Arguments.of("city has 41 characters",
            InvoicePatchRequest.ofCity(ofLength(MAX_CITY_LENGTH + 1)), "billing_city"),
        Arguments.of("date is not yyyy-MM-dd",
            InvoicePatchRequest.ofInvoiceDate("02-01-2026"), "invoice_date"));
  }

  /**
   * Only the buyer may change an invoice: the admin and other users get 404.
   *
   * @param who whose token is used: {@code other user} or {@code admin}
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("peopleWhoAreNotTheBuyer")
  @DisplayName("PATCH /invoices/{id} returns 404 for a user who is not the buyer")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PATCH /invoices/{id} with a new street and the token of another user or of the admin
         (the case under test).
      3. Verify the response status is 404 and the message is "Requested item not found".
      4. Read the invoice and verify its street did not change.
      """)
  void patchInvoiceOfAnotherUserReturns404Test(String who) {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.patch(created.id(), InvoicePatchRequest.ofStreet("Other street 1"),
        tokenOfNonBuyer(who));

    assertThat(response.statusCode()).as("patch the invoice as %s", who).isEqualTo(404);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).as("error message")
            .isEqualTo(NOT_FOUND),
        () -> assertThat(readAsAdmin(created.id()).billingStreet())
            .as("billing street after the rejected patch")
            .isEqualTo(created.billingStreet()));
  }

  /**
   * An id that no invoice has is answered with 404; a request without a token with 401.
   */
  @Test
  @DisplayName("PATCH /invoices/{id} returns 404 for an unknown id and 401 without a token")
  @Description("""
      1. Send PATCH /invoices/<id that does not exist> with a new street and the buyer's token.
      2. Verify the response status is 404 and the message is "Requested item not found".
      3. Create an invoice and send PATCH /invoices/{id} without a token.
      4. Verify the response status is 401.
      """)
  void patchUnknownInvoiceReturns404AndWithoutTokenReturns401Test() {
    InvoiceResponse created = createBuyerInvoice();
    InvoicePatchRequest changes = InvoicePatchRequest.ofStreet("Other street 1");

    Response unknown = invoices.patch("no-such-invoice", changes, tokenOf(fixtures().buyer()));
    Response anonymous = invoices.patch(created.id(), changes, null);

    assertThat(unknown.statusCode()).as("patch an unknown invoice").isEqualTo(404);
    assertAll(
        () -> assertThat(unknown.jsonPath().getString("message")).as("error message")
            .isEqualTo(NOT_FOUND),
        () -> assertThat(anonymous.statusCode()).as("patch the invoice without a token")
            .isEqualTo(401));
  }

  /**
   * {@code POST} and {@code PUT} check the city against the postal code; {@code PATCH} should too.
   * The stand accepts any city.
   */
  @Test
  @Disabled("BUG: PATCH /invoices/{id} does not check the city against the postal code (200)")
  @DisplayName("PATCH /invoices/{id} returns 422 for a city that does not belong to the postal code")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PATCH /invoices/{id} with the buyer's token and the city Berlin (the postal code is
         Austrian).
      3. Verify the response status is 422.
      """)
  void patchWithCityOfAnotherPlaceReturns422Test() {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.patch(created.id(), InvoicePatchRequest.ofCity("Berlin"),
        tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("patch the city that does not match the postal code")
        .isEqualTo(422);
  }

  // ---------------------------------------------------------------- PUT /invoices/{id}/status

  /**
   * The admin sets every status, with a note for the customer; the invoice shows both.
   *
   * @param status the status to set
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("statuses")
  @DisplayName("PUT /invoices/{id}/status returns 200 and sets the status and its message")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PUT /invoices/{id}/status with the admin token, a status (the case under test) and a
         status message.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the invoice and verify the status and the status message.
      """)
  void adminSetsStatusTest(String status) {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.updateStatus(created.id(),
        new InvoiceStatusRequest(status, "Set by an API test"), adminToken());

    assertThat(response.statusCode()).as("set the status %s", status).isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).as("'success' flag").isTrue();
    InvoiceResponse read = readAsAdmin(created.id());
    assertAll(
        () -> assertThat(read.status()).as("invoice status after the update").isEqualTo(status),
        () -> assertThat(read.statusMessage())
            .as("status message")
            .isEqualTo("Set by an API test"));
  }

  static Stream<Arguments> statuses() {
    return Stream.of("AWAITING_FULFILLMENT", "ON_HOLD", "AWAITING_SHIPMENT", "SHIPPED", "COMPLETED")
        .map(Arguments::of);
  }

  /**
   * A status outside the five known ones is rejected with 422 and the status stays.
   *
   * @param caseName what is wrong with the value, shown in the test name
   * @param status   the status to send
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidStatuses")
  @DisplayName("PUT /invoices/{id}/status returns 422 for an invalid status")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PUT /invoices/{id}/status with the admin token and an invalid status (the case under
         test).
      3. Verify the response status is 422 and 'errors' names the field 'status'.
      4. Read the invoice and verify its status is still AWAITING_FULFILLMENT.
      """)
  void setInvalidStatusReturns422Test(String caseName, String status) {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.updateStatus(created.id(), InvoiceStatusRequest.of(status),
        adminToken());

    assertThat(response.statusCode()).as("set an invalid status (%s)", caseName).isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getList("errors.status"))
            .as("error messages of 'status'")
            .isNotEmpty(),
        () -> assertThat(readAsAdmin(created.id()).status())
            .as("invoice status after the rejected update")
            .isEqualTo("AWAITING_FULFILLMENT"));
  }

  static Stream<Arguments> invalidStatuses() {
    return Stream.of(
        Arguments.of("status is null", null),
        Arguments.of("status is not a known one", "DONE"),
        Arguments.of("status is in lower case", "shipped"));
  }

  /**
   * The status message has to be 5 to 50 characters long.
   *
   * @param caseName what is checked, shown in the test name
   * @param message  the status message to send
   * @param accepted whether the API accepts it
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("statusMessages")
  @DisplayName("PUT /invoices/{id}/status accepts a message of 5 to 50 characters only")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PUT /invoices/{id}/status with the admin token, the status ON_HOLD and a message of
         the length under test.
      3. Verify the response status is 200 for 5 and 50 characters, and 422 with 'errors' naming
         'status_message' for 4 and 51.
      """)
  void statusMessageLengthIsCheckedTest(String caseName, String message, boolean accepted) {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.updateStatus(created.id(),
        new InvoiceStatusRequest("ON_HOLD", message), adminToken());

    if (accepted) {
      assertThat(response.statusCode()).as("set the status with a message (%s)", caseName)
          .isEqualTo(200);
    } else {
      assertThat(response.statusCode()).as("set the status with a message (%s)", caseName)
          .isEqualTo(422);
      assertThat(response.jsonPath().getList("errors.status_message"))
          .as("error messages of 'status_message'").isNotEmpty();
    }
  }

  static Stream<Arguments> statusMessages() {
    return Stream.of(
        Arguments.of("message has 4 characters", ofLength(4), false),
        Arguments.of("message has 5 characters", ofLength(5), true),
        Arguments.of("message has 50 characters", ofLength(50), true),
        Arguments.of("message has 51 characters", ofLength(51), false));
  }

  /**
   * An id that no invoice has is answered with 404; a request without a token with 401.
   */
  @Test
  @DisplayName("PUT /invoices/{id}/status returns 404 for an unknown id and 401 without a token")
  @Description("""
      1. Send PUT /invoices/<id that does not exist>/status with SHIPPED and the admin token.
      2. Verify the response status is 404 and the message is "Invoice not found".
      3. Create an invoice and send PUT /invoices/{id}/status with SHIPPED and without a token.
      4. Verify the response status is 401 and the invoice status is still AWAITING_FULFILLMENT.
      """)
  void setStatusOfUnknownInvoiceReturns404AndWithoutTokenReturns401Test() {
    InvoiceResponse created = createBuyerInvoice();

    Response unknown = invoices.updateStatus("no-such-invoice",
        InvoiceStatusRequest.of("SHIPPED"), adminToken());
    Response anonymous = invoices.updateStatus(created.id(), InvoiceStatusRequest.of("SHIPPED"),
        null);

    assertThat(unknown.statusCode()).as("set the status of an unknown invoice").isEqualTo(404);
    assertAll(
        () -> assertThat(unknown.jsonPath().getString("message")).as("error message")
            .isEqualTo("Invoice not found"),
        () -> assertThat(anonymous.statusCode())
            .as("set the status without a token")
            .isEqualTo(401),
        () -> assertThat(readAsAdmin(created.id()).status())
            .as("invoice status after the rejected update")
            .isEqualTo("AWAITING_FULFILLMENT"));
  }

  /**
   * Only an admin should set the order status; the stand lets every logged-in user do it.
   */
  @Test
  @Disabled("BUG: PUT /invoices/{id}/status works for any logged-in user (expected 403 for a non-admin)")
  @DisplayName("PUT /invoices/{id}/status returns 403 for a user who is not an admin")
  @Description("""
      1. Create an invoice for the buyer.
      2. Send PUT /invoices/{id}/status with SHIPPED and the token of another user.
      3. Verify the response status is 403.
      4. Read the invoice and verify its status is still AWAITING_FULFILLMENT.
      """)
  void setStatusAsUserReturns403Test() {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.updateStatus(created.id(), InvoiceStatusRequest.of("SHIPPED"),
        tokenOf(fixtures().other()));

    assertAll(
        () -> assertThat(response.statusCode())
            .as("set the status as a non-admin")
            .isEqualTo(403),
        () -> assertThat(readAsAdmin(created.id()).status())
            .as("invoice status after the rejected update")
            .isEqualTo("AWAITING_FULFILLMENT"));
  }

  // ---------------------------------------------------------------- helpers

  private String tokenOfNonBuyer(String who) {
    return "admin".equals(who) ? adminToken() : tokenOf(fixtures().other());
  }

  private static Arguments invalid(
      String caseName, UnaryOperator<InvoiceRequest> change, String... keys) {
    return Arguments.of(caseName, change, keys);
  }
}
