package helpers;

import api.model.requests.ProductRequest;
import api.model.responses.ProductResponse;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Creates valid {@link ProductRequest}s for {@code POST /products}.
 *
 * <p>Every call returns a new product with a unique name and a random price, so each test owns
 * its data and can find it by name (search) without meeting data of other tests. The API checks
 * nothing about the references (category, brand, image) except that they exist, so they are
 * copied from an existing catalogue product. Negative tests build their invalid request from
 * {@link #valid(ProductResponse)} and replace the one field under test.
 */
public final class ProductRequestFactory {

  /** Largest name the API accepts. */
  public static final int MAX_NAME_LENGTH = 120;
  /** Largest description the API accepts. */
  public static final int MAX_DESCRIPTION_LENGTH = 1250;

  private ProductRequestFactory() {
  }

  /**
   * A valid product with every field filled, including the optional description.
   *
   * @param catalogueProduct an existing product whose category, brand and image the new product
   *                         refers to
   * @return a new request, never {@code null}
   */
  @Step("Build a valid product request")
  public static ProductRequest valid(@Param(mode = Mode.HIDDEN) ProductResponse catalogueProduct) {
    return new ProductRequest(
        uniqueName() + " Hammer",
        "Product created by an API test",
        randomPrice(),
        catalogueProduct.category().id(),
        catalogueProduct.brand().id(),
        false,
        false,
        catalogueProduct.productImage().id(),
        null);
  }

  /**
   * A valid product without the optional description; it is not sent at all.
   *
   * @param catalogueProduct an existing product whose category, brand and image the new product
   *                         refers to
   * @return a new request, never {@code null}
   */
  @Step("Build a valid product request without a description")
  public static ProductRequest validWithoutDescription(
      @Param(mode = Mode.HIDDEN) ProductResponse catalogueProduct) {
    return valid(catalogueProduct).withDescription(null);
  }

  /**
   * A single word that no other call returns and that the search finds as one token: letters and
   * digits only, longer than the 3 characters below which the API searches by substring.
   *
   * @return a new unique word, for example {@code aqa3f9c1d2e7b4a}
   */
  @Step("Generate a unique product name")
  public static String uniqueName() {
    return "aqa" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  /**
   * @return a random price between 1.00 and 100.00 with two decimals
   */
  @Step("Generate a random price")
  public static double randomPrice() {
    return ThreadLocalRandom.current().nextInt(100, 10_001) / 100.0;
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
