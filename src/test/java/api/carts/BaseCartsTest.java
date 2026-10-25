package api.carts;

import api.products.BaseProductsTest;
import api.client.CartsClient;
import api.model.requests.CartCreateRequest;
import api.model.requests.CartItemRequest;
import api.model.responses.CartResponse;
import api.model.responses.ProductResponse;
import helpers.ProductRequestFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for the {@code /carts} API tests: creation of carts and of the products they hold,
 * and the cleanup of both.
 *
 * <p>A cart needs no user, but its items need products. Every test creates its own products (with
 * {@link #createOwnProduct()}) and never changes the seeded ones. A product that sits in a cart
 * cannot be deleted (409), so the carts must go first: JUnit runs the {@code @AfterEach} methods
 * of a subclass before those of its superclass, so {@link #deleteCreatedCarts()} runs before the
 * product cleanup inherited from {@link BaseProductsTest}. JUnit makes a new instance of the class
 * per test, so the lists are private to one test and safe for parallel runs.
 */
public abstract class BaseCartsTest extends BaseProductsTest {

  private static final Logger LOG = LoggerFactory.getLogger(BaseCartsTest.class);

  /** Client of the {@code /carts} endpoints. */
  protected final CartsClient carts = new CartsClient(SPEC);

  /** Ids of the carts this test created. */
  private final List<String> createdCartIds = new ArrayList<>();

  /**
   * Deletes the carts the finished test created. Carts need no token. Cleanup problems are logged,
   * not thrown: they must not turn a passed test into a failed one. A cart the test itself already
   * deleted (404) is fine.
   */
  @AfterEach
  void deleteCreatedCarts() {
    for (String id : createdCartIds) {
      try {
        int status = carts.delete(id).statusCode();
        if (status != 204 && status != 404) {
          LOG.warn("Cleanup: DELETE /carts/{} returned {}", id, status);
        }
      } catch (RuntimeException e) {
        LOG.warn("Cleanup: could not delete cart {}", id, e);
      }
    }
  }

  /**
   * Creates an empty cart as a precondition of a test and schedules its deletion.
   *
   * @return id of the new cart
   */
  protected String createCart() {
    return registered(carts.create());
  }

  /**
   * Creates an empty cart with coordinates as a precondition of a test and schedules its deletion.
   *
   * @param lat latitude
   * @param lng longitude
   * @return id of the new cart
   */
  protected String createCart(double lat, double lng) {
    return registered(carts.create(new CartCreateRequest(lat, lng)));
  }

  /**
   * Creates a regular product of the test's own (see {@link BaseProductsTest#createProduct}).
   *
   * @return the created product
   */
  protected ProductResponse createOwnProduct() {
    return createProduct(ProductRequestFactory.valid(catalogueProduct()));
  }

  /**
   * Creates a rental product of the test's own.
   *
   * @return the created product, whose {@code rental} flag is {@code true}
   */
  protected ProductResponse createOwnRentalProduct() {
    return createProduct(ProductRequestFactory.valid(catalogueProduct()).withRental(true));
  }

  /**
   * Puts a product into a cart as a precondition of a test.
   *
   * @param cartId    cart id
   * @param productId product id
   * @param quantity  quantity to add
   */
  protected void addToCart(String cartId, String productId, int quantity) {
    Response response = carts.addItem(cartId, new CartItemRequest(productId, quantity));
    assertThat(response.statusCode()).as("precondition: add a product to the cart").isEqualTo(200);
  }

  /**
   * Reads a cart as a check of a test.
   *
   * @param cartId cart id
   * @return the cart
   */
  protected CartResponse readCart(String cartId) {
    Response response = carts.getCart(cartId);
    assertThat(response.statusCode()).as("read the cart").isEqualTo(200);
    return response.as(CartResponse.class);
  }

  /**
   * Schedules a cart that the test created itself for deletion after the test.
   *
   * @param cartId id of the cart
   */
  protected void deleteCartAfterTest(String cartId) {
    createdCartIds.add(cartId);
  }

  private String registered(Response response) {
    assertThat(response.statusCode()).as("precondition: create a cart").isEqualTo(201);
    String id = response.jsonPath().getString("id");
    deleteCartAfterTest(id);
    return id;
  }

  /**
   * Builds the body of a request that has a product and a quantity of a type the typed request
   * cannot hold.
   *
   * @param productId product id
   * @param quantity  quantity of any type, for example a text
   * @return the body as a map
   */
  protected static Map<String, Object> itemBody(String productId, Object quantity) {
    return Map.of("product_id", productId, "quantity", quantity);
  }
}
