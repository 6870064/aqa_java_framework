package api;

import api.model.requests.CartCreateRequest;
import api.model.requests.CartItemRequest;
import api.model.responses.CartItem;
import api.model.responses.CartResponse;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the write endpoints of {@code /carts}: create a cart, add an item, set the quantity of
 * an item, remove an item and delete the cart. Carts are anonymous, so the requests carry no
 * token.
 *
 * <p>Every test creates its own carts and products and never changes the seeded ones (the
 * seeded "Thor Hammer" is only put into a cart, never changed); {@link BaseCartsTest} deletes what
 * a test created, carts first. Discounts are covered by {@link CartsDiscountTest}.
 *
 * <p>Known stand defects, as {@link Disabled} tests that expect the correct behaviour: a text
 * instead of coordinates gives 500, and setting the quantity of a product that is not in the cart
 * answers 200 and does nothing.
 */
public class CartsWriteTest extends BaseCartsTest {

  private static final String ITEM_ADDED = "item added or updated";
  private static final String ONE_THOR_HAMMER = "You can only have one Thor Hammer in the cart.";
  private static final String PRODUCT_ID_FIELD = "product_id";
  private static final String QUANTITY_FIELD = "quantity";

  // ---------------------------------------------------------------- POST /carts

  /**
   * A cart is created empty and can be read.
   */
  @Test
  @DisplayName("POST /carts returns 201 and the id of the new cart")
  @Description("""
      1. Send POST /carts without a body.
      2. Verify the response status is 201 and the body has a non-blank 'id'.
      3. Read the cart with GET /carts/{id} and verify it exists and is empty.
      """)
  void createCartReturnsId() {
    Response response = carts.create();

    assertThat(response.statusCode()).isEqualTo(201);
    String cartId = response.jsonPath().getString("id");
    deleteCartAfterTest(cartId);
    assertThat(cartId).isNotBlank();
    CartResponse cart = readCart(cartId);
    assertThat(cart.id()).isEqualTo(cartId);
    assertThat(cart.cartItems()).isEmpty();
  }

  /**
   * Coordinates sent with the cart are kept for the location discount.
   */
  @Test
  @DisplayName("POST /carts keeps the coordinates of the customer")
  @Description("""
      1. Send POST /carts with the JSON body {"lat": 52.37, "lng": 4.9}.
      2. Verify the response status is 201.
      3. Read the cart and verify its lat is 52.37 and its lng is 4.9.
      """)
  void createCartWithCoordinates() {
    Response response = carts.create(new CartCreateRequest(52.37, 4.9));

    assertThat(response.statusCode()).isEqualTo(201);
    String cartId = response.jsonPath().getString("id");
    deleteCartAfterTest(cartId);
    CartResponse cart = readCart(cartId);
    assertThat(cart.lat()).isEqualTo(52.37);
    assertThat(cart.lng()).isEqualTo(4.9);
  }

  /**
   * Coordinates that are not numbers should be rejected like other invalid input; the stand
   * answers 500.
   */
  @Test
  @Disabled("BUG: POST /carts with non-numeric lat and lng returns 500 instead of 422")
  @DisplayName("POST /carts returns 422 for coordinates that are not numbers")
  @Description("""
      1. Send POST /carts with the JSON body {"lat": "abc", "lng": "xyz"}.
      2. Verify the response status is 422.
      """)
  void createCartWithTextCoordinatesReturns422() {
    Response response = carts.create(Map.of("lat", "abc", "lng", "xyz"));

    if (response.statusCode() == 201) {
      deleteCartAfterTest(response.jsonPath().getString("id"));
    }
    assertThat(response.statusCode()).isEqualTo(422);
  }

  // ---------------------------------------------------------------- POST /carts/{id}

  /**
   * A product is added to a cart and shows up in it.
   */
  @Test
  @DisplayName("POST /carts/{id} returns 200 and adds the product to the cart")
  @Description("""
      1. Create a cart and a product of the test's own.
      2. Send POST /carts/{id} with the product id and quantity 2.
      3. Verify the response status is 200 and the result is "item added or updated".
      4. Read the cart and verify it holds one item with that product and quantity 2.
      """)
  void addItemAddsProduct() {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();

    Response response = carts.addItem(cartId, new CartItemRequest(product.id(), 2));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getString("result")).isEqualTo(ITEM_ADDED);
    assertThat(readCart(cartId).cartItems()).singleElement().satisfies(item -> {
      assertThat(item.productId()).isEqualTo(product.id());
      assertThat(item.quantity()).isEqualTo(2);
    });
  }

  /**
   * Different products are different lines of the cart.
   */
  @Test
  @DisplayName("POST /carts/{id} keeps a separate line for each product")
  @Description("""
      1. Create a cart and two products of the test's own.
      2. Add the first product with quantity 1 and the second with quantity 4.
      3. Verify both responses have status 200.
      4. Read the cart and verify it holds two items: each product with its own quantity.
      """)
  void addTwoProductsMakesTwoLines() {
    String cartId = createCart();
    ProductResponse first = createOwnProduct();
    ProductResponse second = createOwnProduct();

    Response firstResponse = carts.addItem(cartId, new CartItemRequest(first.id(), 1));
    Response secondResponse = carts.addItem(cartId, new CartItemRequest(second.id(), 4));

    assertThat(firstResponse.statusCode()).isEqualTo(200);
    assertThat(secondResponse.statusCode()).isEqualTo(200);
    List<CartItem> items = readCart(cartId).cartItems();
    assertThat(items).hasSize(2);
    assertThat(items).filteredOn(item -> item.productId().equals(first.id()))
        .singleElement().satisfies(item -> assertThat(item.quantity()).isEqualTo(1));
    assertThat(items).filteredOn(item -> item.productId().equals(second.id()))
        .singleElement().satisfies(item -> assertThat(item.quantity()).isEqualTo(4));
  }

  /**
   * Adding a product that is already in the cart adds to its quantity.
   */
  @Test
  @DisplayName("POST /carts/{id} adds to the quantity of a product already in the cart")
  @Description("""
      1. Create a cart and a product of the test's own.
      2. Add the product with quantity 2, then add it again with quantity 3.
      3. Verify both responses have status 200.
      4. Read the cart and verify it holds one item for the product with quantity 5.
      """)
  void addSameProductTwiceSumsQuantity() {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();

    Response first = carts.addItem(cartId, new CartItemRequest(product.id(), 2));
    Response second = carts.addItem(cartId, new CartItemRequest(product.id(), 3));

    assertThat(first.statusCode()).isEqualTo(200);
    assertThat(second.statusCode()).isEqualTo(200);
    assertThat(readCart(cartId).cartItems()).singleElement()
        .satisfies(item -> assertThat(item.quantity()).isEqualTo(5));
  }

  /**
   * The smallest and the largest quantity of one request are accepted.
   *
   * @param quantity the quantity at its limit
   */
  @ParameterizedTest(name = "quantity={0}")
  @ValueSource(ints = {1, 99})
  @DisplayName("POST /carts/{id} returns 200 for a quantity at its limit")
  @Description("""
      1. Create a cart and a product of the test's own.
      2. Send POST /carts/{id} with the product id and the quantity at its limit (1 or 99).
      3. Verify the response status is 200.
      4. Read the cart and verify the item has that quantity.
      """)
  void addItemWithQuantityAtLimit(int quantity) {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();

    Response response = carts.addItem(cartId, new CartItemRequest(product.id(), quantity));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(readCart(cartId).cartItems()).singleElement()
        .satisfies(item -> assertThat(item.quantity()).isEqualTo(quantity));
  }

  /**
   * Invalid item data is rejected with 422, and the 'errors' map names exactly the offending
   * field. Nothing is added to the cart.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param request    builds the invalid request from the id of an existing product
   * @param errorField the only field expected in 'errors'
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidItems")
  @DisplayName("POST /carts/{id} returns 422 for invalid data")
  @Description("""
      1. Create a cart and a product of the test's own.
      2. Send POST /carts/{id} with one invalid field (the case under test).
      3. Verify the response status is 422.
      4. Verify 'errors' has exactly one key, the invalid field, with at least one message.
      5. Read the cart and verify it is still empty.
      """)
  void addItemWithInvalidDataReturns422(
      String caseName, Function<String, CartItemRequest> request, String errorField) {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();

    Response response = carts.addItem(cartId, request.apply(product.id()));

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("errors")).containsOnlyKeys(errorField);
    assertThat(response.jsonPath().getList("errors." + errorField)).isNotEmpty();
    assertThat(readCart(cartId).cartItems()).isEmpty();
  }

  static Stream<Arguments> invalidItems() {
    return Stream.of(
        invalid("quantity is null", id -> new CartItemRequest(id, null), QUANTITY_FIELD),
        invalid("quantity is 0", id -> new CartItemRequest(id, 0), QUANTITY_FIELD),
        invalid("quantity is negative", id -> new CartItemRequest(id, -1), QUANTITY_FIELD),
        invalid("quantity is 100", id -> new CartItemRequest(id, 100), QUANTITY_FIELD),
        invalid("product_id is null", id -> new CartItemRequest(null, 1), PRODUCT_ID_FIELD),
        invalid("product does not exist", id -> new CartItemRequest("no-such-product", 1),
            PRODUCT_ID_FIELD));
  }

  /**
   * A quantity that is not a whole number is rejected with 422.
   *
   * @param quantity a value of the wrong type
   */
  @ParameterizedTest(name = "quantity={0}")
  @MethodSource("quantitiesThatAreNotIntegers")
  @DisplayName("POST /carts/{id} returns 422 for a quantity that is not an integer")
  @Description("""
      1. Create a cart and a product of the test's own.
      2. Send POST /carts/{id} with a quantity that is a text or a fraction (the case under test).
      3. Verify the response status is 422.
      4. Verify 'errors' has exactly one key: 'quantity'.
      """)
  void addItemWithNonIntegerQuantityReturns422(Object quantity) {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();

    Response response = carts.addItem(cartId, itemBody(product.id(), quantity));

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("errors")).containsOnlyKeys(QUANTITY_FIELD);
  }

  static Stream<Object> quantitiesThatAreNotIntegers() {
    return Stream.of("abc", 1.5);
  }

  /**
   * Adding to a cart that does not exist is answered with 404.
   */
  @Test
  @DisplayName("POST /carts/{id} returns 404 for an unknown cart")
  @Description("""
      1. Create a product of the test's own.
      2. Send POST /carts/<id that does not exist> with the product id and quantity 1.
      3. Verify the response status is 404.
      4. Verify the message is "Cart not found".
      """)
  void addItemToUnknownCartReturns404() {
    ProductResponse product = createOwnProduct();

    Response response = carts.addItem("no-such-cart", new CartItemRequest(product.id(), 1));

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Cart not found");
  }

  /**
   * The Thor Hammer may be bought only once: two at a time are refused with 400.
   */
  @Test
  @DisplayName("POST /carts/{id} returns 400 for two Thor Hammers at once")
  @Description("""
      1. Create a cart and find the seeded product "Thor Hammer".
      2. Send POST /carts/{id} with the Thor Hammer and quantity 2.
      3. Verify the response status is 400 and the message says only one Thor Hammer is allowed.
      4. Read the cart and verify it is still empty.
      """)
  void addTwoThorHammersReturns400() {
    String cartId = createCart();

    Response response = carts.addItem(cartId, new CartItemRequest(thorHammerId(), 2));

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.jsonPath().getString("message")).isEqualTo(ONE_THOR_HAMMER);
    assertThat(readCart(cartId).cartItems()).isEmpty();
  }

  /**
   * A second Thor Hammer is refused even when each request asks for one.
   */
  @Test
  @DisplayName("POST /carts/{id} returns 400 for a Thor Hammer that is already in the cart")
  @Description("""
      1. Create a cart and find the seeded product "Thor Hammer".
      2. Add the Thor Hammer with quantity 1 and verify the response status is 200.
      3. Add the Thor Hammer with quantity 1 again.
      4. Verify the response status is 400 and the message says only one Thor Hammer is allowed.
      5. Read the cart and verify the Thor Hammer is still there once, with quantity 1.
      """)
  void addThorHammerTwiceReturns400() {
    String cartId = createCart();
    String thorHammerId = thorHammerId();
    Response first = carts.addItem(cartId, new CartItemRequest(thorHammerId, 1));

    Response second = carts.addItem(cartId, new CartItemRequest(thorHammerId, 1));

    assertThat(first.statusCode()).isEqualTo(200);
    assertThat(second.statusCode()).isEqualTo(400);
    assertThat(second.jsonPath().getString("message")).isEqualTo(ONE_THOR_HAMMER);
    assertThat(readCart(cartId).cartItems()).singleElement()
        .satisfies(item -> assertThat(item.quantity()).isEqualTo(1));
  }

  // ---------------------------------------------------------------- PUT /carts/{id}/product/quantity

  /**
   * The quantity is set to the given value, not added to the old one.
   */
  @Test
  @DisplayName("PUT /carts/{id}/product/quantity returns 200 and sets the quantity")
  @Description("""
      1. Create a cart and a product of the test's own, and add the product with quantity 2.
      2. Send PUT /carts/{id}/product/quantity with the product id and quantity 7.
      3. Verify the response status is 200 and the result is "item added or updated".
      4. Read the cart and verify the item has quantity 7 (not 9).
      """)
  void updateQuantitySetsQuantity() {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 2);

    Response response = carts.updateQuantity(cartId, new CartItemRequest(product.id(), 7));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getString("result")).isEqualTo(ITEM_ADDED);
    assertThat(readCart(cartId).cartItems()).singleElement()
        .satisfies(item -> assertThat(item.quantity()).isEqualTo(7));
  }

  /**
   * The smallest and the largest quantity are accepted.
   *
   * @param quantity the quantity at its limit
   */
  @ParameterizedTest(name = "quantity={0}")
  @ValueSource(ints = {1, 99})
  @DisplayName("PUT /carts/{id}/product/quantity returns 200 for a quantity at its limit")
  @Description("""
      1. Create a cart and a product of the test's own, and add the product with quantity 2.
      2. Send PUT /carts/{id}/product/quantity with the quantity at its limit (1 or 99).
      3. Verify the response status is 200.
      4. Read the cart and verify the item has that quantity.
      """)
  void updateQuantityAtLimit(int quantity) {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 2);

    Response response = carts.updateQuantity(cartId, new CartItemRequest(product.id(), quantity));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(readCart(cartId).cartItems()).singleElement()
        .satisfies(item -> assertThat(item.quantity()).isEqualTo(quantity));
  }

  /**
   * Invalid data is rejected with 422, and the quantity in the cart does not change.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param request    builds the invalid request from the id of the product in the cart
   * @param errorField the only field expected in 'errors'
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidItems")
  @DisplayName("PUT /carts/{id}/product/quantity returns 422 for invalid data")
  @Description("""
      1. Create a cart and a product of the test's own, and add the product with quantity 2.
      2. Send PUT /carts/{id}/product/quantity with one invalid field (the case under test).
      3. Verify the response status is 422.
      4. Verify 'errors' has exactly one key, the invalid field, with at least one message.
      5. Read the cart and verify the item still has quantity 2.
      """)
  void updateQuantityWithInvalidDataReturns422(
      String caseName, Function<String, CartItemRequest> request, String errorField) {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 2);

    Response response = carts.updateQuantity(cartId, request.apply(product.id()));

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("errors")).containsOnlyKeys(errorField);
    assertThat(response.jsonPath().getList("errors." + errorField)).isNotEmpty();
    assertThat(readCart(cartId).cartItems()).singleElement()
        .satisfies(item -> assertThat(item.quantity()).isEqualTo(2));
  }

  /**
   * A quantity that is not a whole number is rejected with 422.
   *
   * @param quantity a value of the wrong type
   */
  @ParameterizedTest(name = "quantity={0}")
  @MethodSource("quantitiesThatAreNotIntegers")
  @DisplayName("PUT /carts/{id}/product/quantity returns 422 for a quantity that is not an integer")
  @Description("""
      1. Create a cart and a product of the test's own, and add the product with quantity 2.
      2. Send PUT /carts/{id}/product/quantity with a quantity that is a text or a fraction.
      3. Verify the response status is 422.
      4. Verify 'errors' has exactly one key: 'quantity'.
      """)
  void updateQuantityWithNonIntegerReturns422(Object quantity) {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 2);

    Response response = carts.updateQuantity(cartId, itemBody(product.id(), quantity));

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("errors")).containsOnlyKeys(QUANTITY_FIELD);
  }

  /**
   * Setting the quantity in a cart that does not exist is answered with 404.
   */
  @Test
  @DisplayName("PUT /carts/{id}/product/quantity returns 404 for an unknown cart")
  @Description("""
      1. Create a product of the test's own.
      2. Send PUT /carts/<id that does not exist>/product/quantity with the product id and 3.
      3. Verify the response status is 404.
      4. Verify the message is "Cart doesn't exist".
      """)
  void updateQuantityInUnknownCartReturns404() {
    ProductResponse product = createOwnProduct();

    Response response = carts.updateQuantity("no-such-cart", new CartItemRequest(product.id(), 3));

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Cart doesn't exist");
  }

  /**
   * The Thor Hammer quantity cannot be raised above one.
   */
  @Test
  @DisplayName("PUT /carts/{id}/product/quantity returns 400 for two Thor Hammers")
  @Description("""
      1. Create a cart, find the seeded "Thor Hammer" and add it with quantity 1.
      2. Send PUT /carts/{id}/product/quantity with the Thor Hammer and quantity 2.
      3. Verify the response status is 400 and the message says only one Thor Hammer is allowed.
      4. Read the cart and verify the Thor Hammer still has quantity 1.
      """)
  void updateQuantityOfThorHammerToTwoReturns400() {
    String cartId = createCart();
    String thorHammerId = thorHammerId();
    addToCart(cartId, thorHammerId, 1);

    Response response = carts.updateQuantity(cartId, new CartItemRequest(thorHammerId, 2));

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.jsonPath().getString("message")).isEqualTo(ONE_THOR_HAMMER);
    assertThat(readCart(cartId).cartItems()).singleElement()
        .satisfies(item -> assertThat(item.quantity()).isEqualTo(1));
  }

  /**
   * A product that is not in the cart has no quantity to set; the stand answers 200 and does
   * nothing.
   */
  @Test
  @Disabled("BUG: PUT quantity for a product that is not in the cart returns 200 instead of 404")
  @DisplayName("PUT /carts/{id}/product/quantity returns 404 for a product that is not in the cart")
  @Description("""
      1. Create a cart and a product of the test's own; do not add the product.
      2. Send PUT /carts/{id}/product/quantity with the product id and quantity 3.
      3. Verify the response status is 404.
      """)
  void updateQuantityOfProductNotInCartReturns404() {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();

    Response response = carts.updateQuantity(cartId, new CartItemRequest(product.id(), 3));

    assertThat(response.statusCode()).isEqualTo(404);
  }

  // ---------------------------------------------------------------- DELETE /carts/{id}/product/{productId}

  /**
   * Removing a product takes only its line out of the cart.
   */
  @Test
  @DisplayName("DELETE /carts/{id}/product/{productId} returns 204 and removes only that product")
  @Description("""
      1. Create a cart and two products of the test's own, and add both to the cart.
      2. Send DELETE /carts/{id}/product/{id of the first product}.
      3. Verify the response status is 204 and the body is empty.
      4. Read the cart and verify only the second product is left.
      """)
  void removeProductRemovesOnlyThatProduct() {
    String cartId = createCart();
    ProductResponse first = createOwnProduct();
    ProductResponse second = createOwnProduct();
    addToCart(cartId, first.id(), 1);
    addToCart(cartId, second.id(), 1);

    Response response = carts.removeProduct(cartId, first.id());

    assertThat(response.statusCode()).isEqualTo(204);
    assertThat(response.asString()).isEmpty();
    assertThat(readCart(cartId).cartItems()).extracting(CartItem::productId)
        .containsExactly(second.id());
  }

  /**
   * Removing a product that is not in the cart is not an error: the cart stays as it is.
   */
  @Test
  @DisplayName("DELETE /carts/{id}/product/{productId} returns 204 for a product not in the cart")
  @Description("""
      1. Create a cart and two products of the test's own; add only the first one.
      2. Send DELETE /carts/{id}/product/{id of the second product}.
      3. Verify the response status is 204.
      4. Read the cart and verify the first product is still there.
      """)
  void removeProductNotInCartReturns204() {
    String cartId = createCart();
    ProductResponse inCart = createOwnProduct();
    ProductResponse notInCart = createOwnProduct();
    addToCart(cartId, inCart.id(), 1);

    Response response = carts.removeProduct(cartId, notInCart.id());

    assertThat(response.statusCode()).isEqualTo(204);
    assertThat(readCart(cartId).cartItems()).extracting(CartItem::productId)
        .containsExactly(inCart.id());
  }

  /**
   * Removing a product from a cart that does not exist is answered with 404.
   */
  @Test
  @DisplayName("DELETE /carts/{id}/product/{productId} returns 404 for an unknown cart")
  @Description("""
      1. Create a product of the test's own.
      2. Send DELETE /carts/<id that does not exist>/product/{product id}.
      3. Verify the response status is 404.
      4. Verify the message is "Cart doesnt exists".
      """)
  void removeProductFromUnknownCartReturns404() {
    ProductResponse product = createOwnProduct();

    Response response = carts.removeProduct("no-such-cart", product.id());

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Cart doesnt exists");
  }

  // ---------------------------------------------------------------- DELETE /carts/{id}

  /**
   * A deleted cart is gone, together with its items.
   */
  @Test
  @DisplayName("DELETE /carts/{id} returns 204 and removes the cart")
  @Description("""
      1. Create a cart and a product of the test's own, and add the product to the cart.
      2. Send DELETE /carts/{id}.
      3. Verify the response status is 204 and the body is empty.
      4. Verify GET /carts/{id} now returns 404.
      5. Send the same DELETE again and verify it returns 404 too.
      """)
  void deleteCartRemovesCart() {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 1);

    Response response = carts.delete(cartId);

    assertThat(response.statusCode()).isEqualTo(204);
    assertThat(response.asString()).isEmpty();
    assertThat(carts.getCart(cartId).statusCode()).isEqualTo(404);
    assertThat(carts.delete(cartId).statusCode()).isEqualTo(404);
  }

  /**
   * Nothing can be done with a cart after it is deleted.
   */
  @Test
  @DisplayName("Cart endpoints return 404 for a deleted cart")
  @Description("""
      1. Create a cart and a product of the test's own, add the product and delete the cart.
      2. Send POST /carts/{id} to add the product: verify the status is 404.
      3. Send PUT /carts/{id}/product/quantity: verify the status is 404.
      4. Send DELETE /carts/{id}/product/{productId}: verify the status is 404.
      """)
  void deletedCartIsNotFoundByOtherEndpoints() {
    String cartId = createCart();
    ProductResponse product = createOwnProduct();
    addToCart(cartId, product.id(), 1);
    assertThat(carts.delete(cartId).statusCode()).isEqualTo(204);
    CartItemRequest item = new CartItemRequest(product.id(), 2);

    assertThat(carts.addItem(cartId, item).statusCode()).isEqualTo(404);
    assertThat(carts.updateQuantity(cartId, item).statusCode()).isEqualTo(404);
    assertThat(carts.removeProduct(cartId, product.id()).statusCode()).isEqualTo(404);
  }

  /**
   * Deleting a cart that does not exist is answered with 404.
   */
  @Test
  @DisplayName("DELETE /carts/{id} returns 404 for an unknown id")
  @Description("""
      1. Send DELETE /carts/<id that does not exist>.
      2. Verify the response status is 404.
      3. Verify the message is "Cart doesnt exists".
      """)
  void deleteUnknownCartReturns404() {
    Response response = carts.delete("no-such-cart");

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Cart doesnt exists");
  }

  // ---------------------------------------------------------------- helpers

  /** Id of the seeded "Thor Hammer", which the API allows only once per cart. */
  private String thorHammerId() {
    ProductPage page = products.getProducts(Map.of("q", "Thor Hammer")).as(ProductPage.class);
    return page.data().stream()
        .filter(product -> "Thor Hammer".equals(product.name()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("seeded product 'Thor Hammer' not found"))
        .id();
  }

  private static Arguments invalid(
      String caseName, Function<String, CartItemRequest> request, String errorField) {
    return Arguments.of(caseName, request, errorField);
  }
}
