package api.brands;

import api.base.BaseAuthApiTest;
import api.client.BrandsClient;
import api.model.requests.BrandRequest;
import api.model.responses.Brand;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for the {@code /brands} API tests: creation of test brands and their cleanup.
 *
 * <p>Seeded brands are read-only for tests (products and other tests depend on them). A test that
 * needs a brand creates its own with {@link #createBrand(BrandRequest)} or registers one it
 * created with {@link #deleteAfterTest(String)}; {@link #deleteCreatedBrands()} removes them. JUnit
 * makes a new instance of the class per test, so the list is private to one test and safe for
 * parallel runs.
 */
public abstract class BaseBrandsTest extends BaseAuthApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(BaseBrandsTest.class);

  /** Client of the {@code /brands} endpoints. */
  protected final BrandsClient brands = new BrandsClient(SPEC);

  /** Ids of the brands this test created. */
  private final List<String> createdBrandIds = new ArrayList<>();

  /**
   * Deletes the brands the finished test created (only an admin may do it). Cleanup problems are
   * logged, not thrown: they must not turn a passed test into a failed one. A brand the test
   * itself already deleted (404) is fine. A test that makes a product use its brand deletes the
   * product itself first, otherwise the brand cannot be deleted (409).
   */
  @AfterEach
  void deleteCreatedBrands() {
    if (createdBrandIds.isEmpty()) {
      return;
    }
    try {
      String token = adminToken();
      for (String id : createdBrandIds) {
        int status = brands.delete(id, token).statusCode();
        if (status != 204 && status != 404) {
          LOG.warn("Cleanup: DELETE /brands/{} returned {}", id, status);
        }
      }
    } catch (RuntimeException e) {
      LOG.warn("Cleanup: could not delete brands {}", createdBrandIds, e);
    }
  }

  /**
   * Creates a brand as the admin, as a precondition of a test, and schedules its deletion.
   *
   * @param request brand data
   * @return the created brand
   */
  protected Brand createBrand(BrandRequest request) {
    Response response = brands.create(request, adminToken());
    assertThat(response.statusCode()).as("precondition: create a brand").isEqualTo(201);
    Brand created = response.as(Brand.class);
    deleteAfterTest(created.id());
    return created;
  }

  /**
   * Schedules a brand that the test created itself for deletion after the test.
   *
   * @param id id of the brand
   */
  protected void deleteAfterTest(String id) {
    createdBrandIds.add(id);
  }
}
