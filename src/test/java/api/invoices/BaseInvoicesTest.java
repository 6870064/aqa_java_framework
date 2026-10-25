package api.invoices;

import api.base.BaseAuthApiTest;
import api.client.CartsClient;
import api.client.InvoicesClient;
import api.model.requests.CartItemRequest;
import api.model.requests.InvoiceRequest;
import api.model.responses.InvoiceResponse;
import api.invoices.InvoiceFixtures.Customer;
import helpers.InvoiceRequestFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for the {@code /invoices} API tests: the shared buyers and products
 * ({@link InvoiceFixtures}), carts, invoices as a precondition, and the cleanup of the carts.
 *
 * <p>An invoice cannot be deleted, and neither can its buyer or the products on its lines, so
 * there is nothing to clean up but the carts (an invoice does not touch its cart). Every invoice a
 * test creates stays on the stand until {@code migrate:fresh --seed}; its street starts with
 * {@code AQA}. JUnit makes a new instance of the class per test, so the list of carts is private to
 * one test.
 */
public abstract class BaseInvoicesTest extends BaseAuthApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(BaseInvoicesTest.class);

  /** Client of the {@code /invoices} endpoints. */
  protected final InvoicesClient invoices = new InvoicesClient(SPEC);

  private final CartsClient carts = new CartsClient(SPEC);

  /** Ids of the carts this test created. */
  private final List<String> createdCartIds = new ArrayList<>();

  /**
   * Deletes the carts the finished test created. Cleanup problems are logged, not thrown: they must
   * not turn a passed test into a failed one.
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
   * @return the data shared by the invoice tests of this run
   */
  protected InvoiceFixtures fixtures() {
    return InvoiceFixtures.get();
  }

  /**
   * @param customer a customer of the fixtures
   * @return a fresh access token of the customer
   */
  protected String tokenOf(Customer customer) {
    return InvoiceFixtures.tokenOf(customer);
  }

  /**
   * Creates a cart with the regular product of the fixtures (price 20), as a precondition.
   *
   * @param quantity number of items
   * @return id of the cart
   */
  protected String cartWithProduct(int quantity) {
    String cartId = newCart();
    addToCart(cartId, fixtures().product().id(), quantity);
    return cartId;
  }

  /**
   * Creates a cart with one regular item (price 20) and one rental item (price 10): the combination
   * that gets the cart discount of 15 percent.
   *
   * @return id of the cart
   */
  protected String cartWithRentalAndRegularProduct() {
    String cartId = newCart();
    addToCart(cartId, fixtures().product().id(), 1);
    addToCart(cartId, fixtures().rentalProduct().id(), 1);
    return cartId;
  }

  /**
   * A valid invoice request for a cart, billed to the address of the fixtures.
   *
   * @param cartId id of the cart
   * @return the request
   */
  protected InvoiceRequest validRequest(String cartId) {
    return InvoiceRequestFactory.valid(cartId, fixtures().address());
  }

  /**
   * Creates an invoice as a precondition of a test.
   *
   * @param request invoice data
   * @param token   access token of the buyer
   * @return the invoice as the API returns it on creation
   */
  protected InvoiceResponse createInvoice(InvoiceRequest request, String token) {
    Response response = invoices.create(request, token);
    assertThat(response.statusCode()).as("precondition: create an invoice").isEqualTo(201);
    return response.as(InvoiceResponse.class);
  }

  /**
   * Creates an invoice of the buyer for two regular items (a total of 40), with its own cart.
   *
   * @return the invoice as the API returns it on creation
   */
  protected InvoiceResponse createBuyerInvoice() {
    return createInvoice(validRequest(cartWithProduct(2)), tokenOf(fixtures().buyer()));
  }

  /**
   * Reads an invoice as the admin, who may read every one.
   *
   * @param id invoice id
   * @return the invoice with lines and payment
   */
  protected InvoiceResponse readAsAdmin(String id) {
    Response response = invoices.getInvoice(id, adminToken());
    assertThat(response.statusCode()).as("read the invoice as the admin").isEqualTo(200);
    return response.as(InvoiceResponse.class);
  }

  private String newCart() {
    Response response = carts.create();
    assertThat(response.statusCode()).as("precondition: create a cart").isEqualTo(201);
    String id = response.jsonPath().getString("id");
    createdCartIds.add(id);
    return id;
  }

  private void addToCart(String cartId, String productId, int quantity) {
    Response response = carts.addItem(cartId, new CartItemRequest(productId, quantity));
    assertThat(response.statusCode()).as("precondition: add a product to the cart").isEqualTo(200);
  }
}
