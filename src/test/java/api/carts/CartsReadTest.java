package api.carts;

import api.model.responses.CartItem;
import api.model.responses.CartResponse;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of {@code GET /carts/{cartId}}, the only read endpoint of {@code /carts}. Carts are
 * anonymous, so the requests carry no token.
 *
 * <p>Each test creates its own cart and product; {@link BaseCartsTest} deletes them afterwards.
 */
public class CartsReadTest extends BaseCartsTest {

  /**
   * A new cart is empty and has no discount and no coordinates.
   */
  @Test
  @DisplayName("GET /carts/{id} returns 200 and an empty new cart")
  @Description("""
      1. Create a cart through the API.
      2. Request it: GET /carts/{id}.
      3. Verify the response status is 200 and the id equals the created one.
      4. Verify 'cart_items' is empty, and the additional discount, lat and lng are null.
      """)
  void getEmptyCartTest() {
    String cartId = createCart();

    Response response = carts.getCart(cartId);

    assertThat(response.statusCode()).as("get the cart").isEqualTo(200);
    CartResponse cart = response.as(CartResponse.class);
    assertAll(
        () -> assertThat(cart.id()).as("cart id").isEqualTo(cartId),
        () -> assertThat(cart.cartItems()).as("items of a new cart").isEmpty(),
        () -> assertThat(cart.additionalDiscountPercentage())
            .as("cart discount of a new cart")
            .isNull(),
        () -> assertThat(cart.lat()).as("latitude of a new cart").isNull(),
        () -> assertThat(cart.lng()).as("longitude of a new cart").isNull());
  }

  /**
   * A cart line carries the quantity and the product it was added with.
   */
  @Test
  @DisplayName("GET /carts/{id} returns the items of the cart with their products")
  @Description("""
      1. Create a cart and a product of the test's own through the API.
      2. Add the product to the cart with quantity 3.
      3. Request the cart: GET /carts/{id}.
      4. Verify the response status is 200 and the cart holds exactly one item.
      5. Verify the item belongs to the cart, has the product id and quantity 3, and no discount.
      6. Verify the nested product has the name and price of the created product.
      """)
  void getCartWithItemTest() {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 3);

    Response response = carts.getCart(cartId);

    assertThat(response.statusCode()).as("get the cart with an item").isEqualTo(200);
    CartResponse cart = response.as(CartResponse.class);
    assertThat(cart.cartItems()).as("cart items").singleElement().satisfies((CartItem item) -> {
      assertThat(item.id()).as("cart item id").isNotBlank();
      assertThat(item.cartId()).as("cart id of the item").isEqualTo(cartId);
      assertThat(item.productId()).as("product id of the item").isEqualTo(product.id());
      assertThat(item.quantity()).as("quantity of the item").isEqualTo(3);
      assertThat(item.discountPercentage()).as("discount of the item").isNull();
      assertThat(item.product().name()).as("product name of the item")
          .isEqualTo(product.name());
      assertThat(item.product().price()).as("product price of the item")
          .isEqualTo(product.price());
    });
  }

  /**
   * An id that no cart has is answered with 404 and a message.
   */
  @Test
  @DisplayName("GET /carts/{id} returns 404 for an unknown id")
  @Description("""
      1. Request GET /carts/<id that does not exist>.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void getUnknownCartReturns404Test() {
    Response response = carts.getCart("no-such-cart");

    assertThat(response.statusCode()).as("get an unknown cart").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo("Requested item not found");
  }
}
