package helpers;

import api.model.requests.ProductSpecRequest;
import io.qameta.allure.Step;

import java.util.UUID;

/**
 * Creates valid {@link ProductSpecRequest}s for {@code POST /products/{id}/specs}.
 *
 * <p>Every call returns a specification with a unique name, so each test owns its data and finds
 * it in the shared {@code GET /product-specs/names} list without meeting data of other tests.
 * Negative tests build their invalid request from {@link #valid()} and replace the one field
 * under test.
 */
public final class ProductSpecRequestFactory {

  /** Largest name the API accepts. */
  public static final int MAX_NAME_LENGTH = 100;
  /** Largest value the API accepts. */
  public static final int MAX_VALUE_LENGTH = 255;
  /** Largest unit the API accepts. */
  public static final int MAX_UNIT_LENGTH = 30;

  private ProductSpecRequestFactory() {
  }

  /**
   * A valid specification with every field filled: unique name, value {@code 42}, unit
   * {@code mm}.
   *
   * @return a new request, never {@code null}
   */
  @Step("Build a valid product spec request")
  public static ProductSpecRequest valid() {
    return new ProductSpecRequest(uniqueName(), "42", "mm");
  }

  /**
   * A valid specification without the optional unit; it is not sent at all.
   *
   * @return a new request, never {@code null}
   */
  @Step("Build a valid product spec request without a unit")
  public static ProductSpecRequest validWithoutUnit() {
    return valid().withSpecUnit(null);
  }

  /**
   * @return a name that no other call returns, for example {@code aqa3f9c1d2e7b4a Length}
   */
  @Step("Generate a unique spec name")
  public static String uniqueName() {
    return "aqa" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + " Length";
  }

  /**
   * A unique name of the given length: the unique name padded with letters.
   *
   * @param length number of characters, at least the length of {@link #uniqueName()}
   * @return a new unique name
   */
  @Step("Build a spec name of {length} characters")
  public static String nameOfLength(int length) {
    String name = uniqueName();
    return name + "a".repeat(length - name.length());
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
