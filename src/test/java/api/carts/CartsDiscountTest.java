package api.carts;

import api.model.responses.CartItem;
import api.model.responses.CartResponse;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Tests of the two discounts of a cart: the cart discount for a rental together with a regular
 * product, and the location discount that depends on the coordinates the cart was created with.
 * Discounts are read with {@code GET /carts/{id}}.
 *
 * <p>Each test creates its own cart and products; {@link BaseCartsTest} deletes them afterwards.
 */
public class CartsDiscountTest extends BaseCartsTest {

  /** Cart discount in percent for a rental together with a regular product. */
  private static final int RENTAL_DISCOUNT = 15;

  /**
   * A rental bought together with a regular product makes the whole cart 15% cheaper; the
   * discount goes away with the rental.
   */
  @Test
  @DisplayName("GET /carts/{id} shows a 15% cart discount for a rental and a regular product")
  @Description("""
      1. Create a cart, a regular product and a rental product of the test's own.
      2. Add the regular product and verify the cart discount is null.
      3. Add the rental product and verify the additional discount percentage is 15.
      4. Remove the rental product from the cart (DELETE /carts/{id}/product/{productId}).
      5. Verify the additional discount percentage is null again.
      """)
  void rentalWithRegularProductGivesCartDiscountTest() {
    String cartId = createCart();
    ProductResponse regular = createOwnProduct();
    ProductResponse rental = createOwnRentalProduct();

    addToCart(cartId, regular.id(), 1);
    assertThat(readCart(cartId).additionalDiscountPercentage())
        .as("cart discount with a regular product only").isNull();

    addToCart(cartId, rental.id(), 1);
    assertThat(readCart(cartId).additionalDiscountPercentage())
        .as("cart discount with a rental and a regular product").isEqualTo(RENTAL_DISCOUNT);

    assertThat(carts.removeProduct(cartId, rental.id()).statusCode())
        .as("remove the rental from the cart").isEqualTo(204);
    assertThat(readCart(cartId).additionalDiscountPercentage())
        .as("cart discount after the rental is removed").isNull();
  }

  /**
   * A rental alone gets no cart discount: it needs a regular product next to it.
   */
  @Test
  @DisplayName("GET /carts/{id} shows no cart discount for a rental alone")
  @Description("""
      1. Create a cart and a rental product of the test's own.
      2. Add the rental product to the cart.
      3. Read the cart and verify the additional discount percentage is null.
      """)
  void rentalAloneGivesNoCartDiscountTest() {
    String cartId = createCart();
    ProductResponse rental = createOwnRentalProduct();
    addToCart(cartId, rental.id(), 1);

    CartResponse cart = readCart(cartId);

    assertThat(cart.additionalDiscountPercentage()).as("cart discount for a rental alone")
        .isNull();
  }

  /**
   * The item gets the discount of the city its cart was created near, and the cart shows the
   * discounted unit price.
   *
   * @param caseName         the place, shown in the test name
   * @param lat              latitude of the cart
   * @param lng              longitude of the cart
   * @param expectedDiscount discount in percent the item must get
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("locations")
  @DisplayName("GET /carts/{id} shows the location discount of the items")
  @Description("""
      1. Create a cart with the coordinates under test, and a product of the test's own.
      2. Add the product to the cart.
      3. Read the cart and verify the item's discount percentage equals the expected one.
      4. Verify the discounted price is the price reduced by that percentage (to the cent), or
         absent when the discount is 0.
      """)
  void locationGivesDiscountTest(String caseName, double lat, double lng, int expectedDiscount) {
    String cartId = createCart(lat, lng);
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 1);

    CartResponse cart = readCart(cartId);

    assertThat(cart.cartItems()).as("cart items").singleElement().satisfies((CartItem item) -> {
      assertThat(item.discountPercentage()).as("location discount of the item")
          .isEqualTo(expectedDiscount);
      if (expectedDiscount == 0) {
        assertThat(item.discountedPrice()).as("discounted price when there is no discount")
            .isNull();
      } else {
        assertThat(item.discountedPrice())
            .as("discounted price of the item")
            .isCloseTo(product.price() * (100 - expectedDiscount) / 100.0, within(0.01));
      }
    });
  }

  /**
   * A cart at the exact zero meridian is in London's area and should get its discount; the stand
   * treats a coordinate of 0 as "no coordinate" and gives none.
   */
  @Test
  @Disabled("BUG: no location discount when lat or lng is exactly 0 (London at lng 0 gets none)")
  @DisplayName("GET /carts/{id} shows the London discount for a cart at longitude 0")
  @Description("""
      1. Create a cart with lat 51 and lng 0 (inside the London area), and a product of the test's
         own.
      2. Add the product to the cart.
      3. Read the cart and verify the item's discount percentage is 25.
      """)
  void zeroLongitudeGivesLondonDiscountTest() {
    String cartId = createCart(51.0, 0.0);
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 1);

    CartResponse cart = readCart(cartId);

    assertThat(cart.cartItems()).as("cart items").singleElement()
        .satisfies(item -> assertThat(item.discountPercentage())
            .as("London discount of the item at longitude 0").isEqualTo(25));
  }

  static Stream<Arguments> locations() {
    return Stream.of(
        Arguments.of("New York", 41.0, 74.0, 5),
        Arguments.of("Mumbai", 19.0, 73.0, 10),
        Arguments.of("Tokyo", 35.0, 139.0, 15),
        Arguments.of("Amsterdam", 52.0, 5.0, 20),
        Arguments.of("London", 51.5, -0.12, 25),
        Arguments.of("2 degrees from Amsterdam (the edge of the area)", 54.0, 5.0, 20),
        Arguments.of("just outside the Amsterdam area", 54.01, 5.0, 0),
        Arguments.of("far from every city", 10.0, 10.0, 0));
  }
}
