package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code POST /invoices}, {@code POST /invoices/guest} and
 * {@code PUT /invoices/{id}}.
 *
 * <p>A required field set to {@code null} is sent as {@code null}, so negative tests can use it.
 * {@code billingState}, {@code billingPostalCode} and the three guest fields are optional and are
 * left out of the JSON when {@code null}; the guest fields are only used by
 * {@code /invoices/guest}, where they are required. The billing city and state have to be the ones
 * {@code GET /postcode-lookup} gives for the country and the postal code.
 *
 * @param paymentMethod     {@code bank-transfer}, {@code cash-on-delivery}, {@code credit-card},
 *                          {@code buy-now-pay-later} or {@code gift-card}
 * @param paymentDetails    details of the method, see {@link PaymentRequest}
 * @param billingStreet     street, up to 70 characters
 * @param billingCity       city, up to 40 characters
 * @param billingState      state, up to 40 characters, optional
 * @param billingCountry    country, up to 40 characters
 * @param billingPostalCode postal code, up to 10 characters, optional
 * @param cartId            id of the cart to invoice
 * @param guestEmail        email of a guest buyer, only for {@code /invoices/guest}
 * @param guestFirstName    first name of a guest buyer, only for {@code /invoices/guest}
 * @param guestLastName     last name of a guest buyer, only for {@code /invoices/guest}
 */
public record InvoiceRequest(
    @JsonProperty("payment_method") String paymentMethod,
    @JsonProperty("payment_details") Object paymentDetails,
    @JsonProperty("billing_street") String billingStreet,
    @JsonProperty("billing_city") String billingCity,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("billing_state") String billingState,
    @JsonProperty("billing_country") String billingCountry,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("billing_postal_code")
    String billingPostalCode,
    @JsonProperty("cart_id") String cartId,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("guest_email") String guestEmail,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("guest_first_name")
    String guestFirstName,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("guest_last_name")
    String guestLastName) {

  /**
   * @param payment new payment method and details
   * @return a copy of this request with the payment replaced
   */
  public InvoiceRequest withPayment(PaymentRequest payment) {
    return new InvoiceRequest(payment.paymentMethod(), payment.paymentDetails(), billingStreet,
        billingCity, billingState, billingCountry, billingPostalCode, cartId, guestEmail,
        guestFirstName, guestLastName);
  }

  /**
   * @param paymentMethod new payment method, may be {@code null}
   * @return a copy of this request with only the payment method replaced
   */
  public InvoiceRequest withPaymentMethod(String paymentMethod) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param billingStreet new street, may be {@code null}
   * @return a copy of this request with only the street replaced
   */
  public InvoiceRequest withBillingStreet(String billingStreet) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param billingCity new city, may be {@code null}
   * @return a copy of this request with only the city replaced
   */
  public InvoiceRequest withBillingCity(String billingCity) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param billingState new state, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the state replaced
   */
  public InvoiceRequest withBillingState(String billingState) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param billingCountry new country, may be {@code null}
   * @return a copy of this request with only the country replaced
   */
  public InvoiceRequest withBillingCountry(String billingCountry) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param billingPostalCode new postal code, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the postal code replaced
   */
  public InvoiceRequest withBillingPostalCode(String billingPostalCode) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param cartId new cart id, may be {@code null}
   * @return a copy of this request with only the cart replaced
   */
  public InvoiceRequest withCartId(String cartId) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param guestEmail new guest email, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the guest email replaced
   */
  public InvoiceRequest withGuestEmail(String guestEmail) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param guestFirstName new guest first name, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the guest first name replaced
   */
  public InvoiceRequest withGuestFirstName(String guestFirstName) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }

  /**
   * @param guestLastName new guest last name, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the guest last name replaced
   */
  public InvoiceRequest withGuestLastName(String guestLastName) {
    return new InvoiceRequest(paymentMethod, paymentDetails, billingStreet, billingCity,
        billingState, billingCountry, billingPostalCode, cartId, guestEmail, guestFirstName,
        guestLastName);
  }
}
