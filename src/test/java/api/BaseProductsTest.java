package api;

import api.client.ProductsClient;
import api.client.UsersClient;
import api.model.requests.LoginRequest;
import api.model.requests.ProductRequest;
import api.model.responses.LoginResponse;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import config.Config;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for the {@code /products} API tests: tokens, the seeded catalogue product used as a
 * template, creation of test products and their cleanup.
 *
 * <p>Seeded products are read-only for tests (other tests read them). A test that needs a
 * product creates its own with {@link #createProduct(ProductRequest)} or registers one it created
 * with {@link #deleteAfterTest(String)}; {@link #deleteCreatedProducts()} removes them. JUnit makes
 * a new instance of the class per test, so the list is private to one test and safe for parallel
 * runs.
 */
public abstract class BaseProductsTest extends BaseApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(BaseProductsTest.class);

  /** Client of the {@code /products} endpoints. */
  protected final ProductsClient products = new ProductsClient(SPEC);

  /** Ids of the products this test created. */
  private final List<String> createdProductIds = new ArrayList<>();

  /**
   * Deletes the products the finished test created (only an admin may do it). Cleanup problems are
   * logged, not thrown: they must not turn a passed test into a failed one. A product the test
   * itself already deleted (404) is fine.
   */
  @AfterEach
  void deleteCreatedProducts() {
    if (createdProductIds.isEmpty()) {
      return;
    }
    try {
      String token = adminToken();
      for (String id : createdProductIds) {
        int status = products.delete(id, token).statusCode();
        if (status != 204 && status != 404) {
          LOG.warn("Cleanup: DELETE /products/{} returned {}", id, status);
        }
      }
    } catch (RuntimeException e) {
      LOG.warn("Cleanup: could not delete products {}", createdProductIds, e);
    }
  }

  /**
   * Logs in as the admin. The token lives 300 s, so every caller gets a fresh one.
   *
   * @return access token of the admin test account
   */
  protected String adminToken() {
    return login(Config.adminEmail(), Config.adminPassword());
  }

  /**
   * Logs in as the customer.
   *
   * @return access token of the customer test account
   */
  protected String customerToken() {
    return login(Config.customerEmail(), Config.customerPassword());
  }

  /**
   * First product of the catalogue; tests copy its category, brand and image into the products
   * they create.
   *
   * @return a seeded product, never {@code null}
   */
  protected ProductResponse catalogueProduct() {
    ProductPage page = products.getProducts(1).as(ProductPage.class);
    assertThat(page.data()).as("seeded catalogue is not empty").isNotEmpty();
    return page.data().get(0);
  }

  /**
   * Creates a product as the admin, as a precondition of a test, and schedules its deletion.
   *
   * @param request product data
   * @return the created product
   */
  protected ProductResponse createProduct(ProductRequest request) {
    Response response = products.create(request, adminToken());
    assertThat(response.statusCode()).as("precondition: create a product").isEqualTo(201);
    ProductResponse created = response.as(ProductResponse.class);
    deleteAfterTest(created.id());
    return created;
  }

  /**
   * Schedules a product that the test created itself for deletion after the test.
   *
   * @param id id of the product
   */
  protected void deleteAfterTest(String id) {
    createdProductIds.add(id);
  }

  private String login(String email, String password) {
    Response response = new UsersClient(SPEC).login(new LoginRequest(email, password));
    assertThat(response.statusCode()).as("precondition: log in as " + email).isEqualTo(200);
    return response.as(LoginResponse.class).accessToken();
  }
}
