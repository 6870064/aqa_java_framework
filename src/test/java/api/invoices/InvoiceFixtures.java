package api.invoices;

import api.client.PostcodeClient;
import api.client.ProductsClient;
import api.client.RegisterUserClient;
import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.requests.ProductRequest;
import api.model.requests.UserRequest;
import api.model.responses.LoginResponse;
import api.model.responses.PostcodeLookupResponse;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import config.Config;
import helpers.ProductRequestFactory;
import helpers.UserRequestFactory;
import io.restassured.response.Response;

import java.util.Map;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Data the invoice tests share: two buyers, a regular and a rental product, and the address that
 * all billing addresses use.
 *
 * <p>An invoice cannot be deleted, and neither can the user who owns it nor a product that is on
 * its lines. So creating a user and products per test would leave them all on the stand. Instead
 * they are created once per test run (the first test that asks), kept for the whole run and shared
 * by every invoice test class. Nothing about them changes after creation, so sharing is safe; the
 * tests create their own carts and invoices. Passwords stay in memory only, tokens are never cached
 * (a token lives 300 s): every request that needs one logs in again.
 *
 * @param buyer         user who creates and owns the invoices of the tests
 * @param other         a second user, who must not reach the invoices of the buyer
 * @param product       product of a price of 20, in carts as the regular item
 * @param rentalProduct product of a price of 10 that is a rental; a rental plus a regular item in
 *                      one cart gives the cart discount
 * @param address       address of the postal code that all billing addresses use
 */
record InvoiceFixtures(
    Customer buyer,
    Customer other,
    ProductResponse product,
    ProductResponse rentalProduct,
    PostcodeLookupResponse address) {

  /** Price of {@link #product}. */
  static final double PRODUCT_PRICE = 20.0;
  /** Price of {@link #rentalProduct}. */
  static final double RENTAL_PRICE = 10.0;

  private static volatile InvoiceFixtures instance;

  /**
   * A user the fixtures registered.
   *
   * @param id       user id
   * @param email    login email
   * @param password login password
   */
  record Customer(String id, String email, String password) {
  }

  /**
   * @return the fixtures of this run, created by the first call
   */
  static InvoiceFixtures get() {
    InvoiceFixtures result = instance;
    if (result == null) {
      synchronized (InvoiceFixtures.class) {
        result = instance;
        if (result == null) {
          result = create();
          instance = result;
        }
      }
    }
    return result;
  }

  /**
   * Logs a customer in.
   *
   * @param customer a customer of the fixtures
   * @return a new access token
   */
  static String tokenOf(Customer customer) {
    return login(customer.email(), customer.password());
  }

  private static InvoiceFixtures create() {
    ProductsClient products = new ProductsClient(SPEC);
    ProductPage page = products.getProducts(1).as(ProductPage.class);
    assertThat(page.data()).as("seeded catalogue is not empty").isNotEmpty();
    ProductResponse template = page.data().get(0);
    String adminToken = login(Config.adminEmail(), Config.adminPassword());
    return new InvoiceFixtures(
        registerCustomer(),
        registerCustomer(),
        createProduct(products, adminToken,
            ProductRequestFactory.valid(template).withPrice(PRODUCT_PRICE)),
        createProduct(products, adminToken,
            ProductRequestFactory.valid(template).withPrice(RENTAL_PRICE).withRental(true)),
        lookupAddress());
  }

  private static Customer registerCustomer() {
    UserRequest request = UserRequestFactory.valid();
    Response response = new RegisterUserClient(SPEC).register(request);
    assertThat(response.statusCode()).as("fixture: register a user").isEqualTo(201);
    return new Customer(response.jsonPath().getString("id"), request.email(), request.password());
  }

  private static ProductResponse createProduct(
      ProductsClient products, String adminToken, ProductRequest request) {
    Response response = products.create(request, adminToken);
    assertThat(response.statusCode()).as("fixture: create a product").isEqualTo(201);
    return response.as(ProductResponse.class);
  }

  private static PostcodeLookupResponse lookupAddress() {
    Response response = new PostcodeClient(SPEC)
        .lookup(Map.of("country", "AT", "postcode", "1010"));
    assertThat(response.statusCode()).as("fixture: look the billing address up").isEqualTo(200);
    return response.as(PostcodeLookupResponse.class);
  }

  private static String login(String email, String password) {
    Response response = new UsersClient(SPEC).login(new LoginRequest(email, password));
    assertThat(response.statusCode()).as("fixture: log in as " + email).isEqualTo(200);
    return response.as(LoginResponse.class).accessToken();
  }
}
