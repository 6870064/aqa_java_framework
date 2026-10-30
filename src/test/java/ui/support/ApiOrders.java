package ui.support;

import api.base.AuthTokens;
import api.client.CartsClient;
import api.client.InvoicesClient;
import api.client.PostcodeClient;
import api.client.ProductsClient;
import api.client.RegisterUserClient;
import api.model.requests.CartItemRequest;
import api.model.requests.InvoiceRequest;
import api.model.requests.UserRequest;
import api.model.responses.InvoiceResponse;
import api.model.responses.PostcodeLookupResponse;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import helpers.InvoiceRequestFactory;
import helpers.ProductRequestFactory;
import helpers.UserRequestFactory;
import io.qameta.allure.Step;
import io.restassured.response.Response;

import java.util.Map;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Preconditions of UI tests, made through the API: a customer, a product in stock and an order.
 *
 * <p>A UI test that checks what happens after an order (the invoice list, the invoice details) must
 * not click through the whole checkout to get one; that is slow and makes the test fail for reasons
 * that have nothing to do with it. Everything here is created for the test alone, so tests do not
 * share a user, a cart or a product.
 *
 * <p>An invoice cannot be deleted, and neither can its owner or the products on its lines, so what
 * is created here stays on the stand until {@code migrate:fresh --seed}.
 */
public final class ApiOrders {

  /** Units in stock of a created product: far more than any test buys. */
  public static final int PRODUCT_STOCK = 100;

  private ApiOrders() {
  }

  /**
   * Registers a new customer.
   *
   * @return the customer with the credentials to log in
   */
  @Step("Register a customer through the API")
  public static TestCustomer registerCustomer() {
    UserRequest request = UserRequestFactory.valid();
    Response response = new RegisterUserClient(SPEC).register(request);
    assertThat(response.statusCode()).as("precondition: register a customer").isEqualTo(201);
    return new TestCustomer(response.jsonPath().getString("id"), request.email(),
        request.password());
  }

  /**
   * Creates a product that is in stock, with a unique name and a random price. It copies the
   * category, brand and image of a seeded product.
   *
   * @return the created product
   */
  @Step("Create a product in stock through the API")
  public static ProductResponse createProduct() {
    ProductsClient products = new ProductsClient(SPEC);
    ProductResponse template = products.getProducts(1).as(ProductPage.class).data().get(0);
    Response response = products.create(
        ProductRequestFactory.valid(template).withStock(PRODUCT_STOCK), AuthTokens.admin());
    assertThat(response.statusCode()).as("precondition: create a product").isEqualTo(201);
    return response.as(ProductResponse.class);
  }

  /**
   * Places an order of a product for a customer, paid cash on delivery.
   *
   * @param customer customer who buys
   * @param product  product to buy
   * @param quantity how many units to buy
   * @return the placed order
   */
  @Step("Place an order of {quantity} item(s) through the API")
  public static PlacedOrder placeOrder(TestCustomer customer, ProductResponse product,
      int quantity) {
    CartsClient carts = new CartsClient(SPEC);
    Response cart = carts.create();
    assertThat(cart.statusCode()).as("precondition: create a cart").isEqualTo(201);
    String cartId = cart.jsonPath().getString("id");
    Response added = carts.addItem(cartId, new CartItemRequest(product.id(), quantity));
    assertThat(added.statusCode()).as("precondition: add the product to the cart").isEqualTo(200);

    InvoiceRequest request = InvoiceRequestFactory.valid(cartId, lookupAddress());
    InvoicesClient invoices = new InvoicesClient(SPEC);
    String token = AuthTokens.of(customer.email(), customer.password());
    Response created = invoices.create(request, token);
    assertThat(created.statusCode()).as("precondition: place the order").isEqualTo(201);

    // The answer to POST has the date as an ISO timestamp, while every read, and the UI, show
    // "yyyy-MM-dd HH:mm:ss". The order is the invoice as it is read back.
    Response read = invoices.getInvoice(created.jsonPath().getString("id"), token);
    assertThat(read.statusCode()).as("precondition: read the invoice").isEqualTo(200);
    InvoiceResponse invoice = read.as(InvoiceResponse.class);

    carts.delete(cartId);
    return new PlacedOrder(customer, request, invoice, product, quantity);
  }

  private static PostcodeLookupResponse lookupAddress() {
    Response response = new PostcodeClient(SPEC)
        .lookup(Map.of("country", "PL", "postcode", "54-610"));
    assertThat(response.statusCode()).as("precondition: look the billing address up")
        .isEqualTo(200);
    return response.as(PostcodeLookupResponse.class);
  }
}
