package helpers;

import api.model.requests.InvoiceRequest;
import api.model.responses.PostcodeLookupResponse;
import io.qameta.allure.Step;

import java.util.List;
import java.util.UUID;

/**
 * Creates valid {@link InvoiceRequest}s for {@code POST /invoices} and {@code POST /invoices/guest}.
 *
 * <p>The API compares the billing city and state with what {@code GET /postcode-lookup} says for
 * the country and the postal code, so the address comes from such a lookup, not from the factory.
 * Every request has a street with a unique word, so a test can find its own invoice by the search.
 * An invoice cannot be deleted, so every invoice a test creates stays on the stand; the street
 * starts with {@code AQA} to make them easy to spot. Negative tests build their invalid request
 * from {@link #valid} and replace the one field under test.
 */
public final class InvoiceRequestFactory {

  /** Largest street the API accepts. */
  public static final int MAX_STREET_LENGTH = 70;
  /** Largest city the API accepts. */
  public static final int MAX_CITY_LENGTH = 40;
  /** Largest state the API accepts. */
  public static final int MAX_STATE_LENGTH = 40;
  /** Largest postal code the API accepts. */
  public static final int MAX_POSTAL_CODE_LENGTH = 10;

  private InvoiceRequestFactory() {
  }

  /**
   * A valid invoice paid cash on delivery, for a registered buyer.
   *
   * @param cartId  id of the cart to invoice
   * @param address address of a lookup of the country and postal code to bill
   * @return a new request, never {@code null}
   */
  @Step("Build a valid invoice request for the cart '{cartId}'")
  public static InvoiceRequest valid(String cartId, PostcodeLookupResponse address) {
    return new InvoiceRequest(
        "cash-on-delivery",
        List.of(),
        "AQA " + uniqueWord() + " street",
        address.city(),
        address.state(),
        address.country(),
        address.postcode(),
        cartId,
        null,
        null,
        null);
  }

  /**
   * A valid invoice of a guest buyer: the same as {@link #valid} plus the guest data.
   *
   * @param cartId  id of the cart to invoice
   * @param address address of a lookup of the country and postal code to bill
   * @return a new request, never {@code null}
   */
  @Step("Build a valid guest invoice request for the cart '{cartId}'")
  public static InvoiceRequest validGuest(String cartId, PostcodeLookupResponse address) {
    return valid(cartId, address)
        .withGuestEmail("aqa-guest-" + UUID.randomUUID() + "@example.com")
        .withGuestFirstName("Guest")
        .withGuestLastName("Buyer");
  }

  /**
   * A single word that no other call returns and that the search finds in a street.
   *
   * @return a new unique word, for example {@code aqa3f9c1d2e7b4a}
   */
  @Step("Generate a unique word")
  public static String uniqueWord() {
    return "aqa" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  /**
   * @param length number of characters
   * @return a string of {@code length} letters {@code a}
   */
  @Step("Build a text of {length} characters")
  public static String ofLength(int length) {
    return "a".repeat(length);
  }
}
