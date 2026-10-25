package api.categories;

import api.base.BaseAuthApiTest;
import api.client.CategoriesClient;
import api.model.requests.CategoryRequest;
import api.model.responses.Category;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for the {@code /categories} API tests: creation of test categories and their cleanup.
 *
 * <p>Seeded categories are read-only for tests (products and other tests depend on them). A test
 * that needs a category creates its own with {@link #createCategory(CategoryRequest)} or registers
 * one it created with {@link #deleteAfterTest(String)}; {@link #deleteCreatedCategories()} removes
 * them. JUnit makes a new instance of the class per test, so the list is private to one test and
 * safe for parallel runs.
 */
public abstract class BaseCategoriesTest extends BaseAuthApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(BaseCategoriesTest.class);

  /** Client of the {@code /categories} endpoints. */
  protected final CategoriesClient categories = new CategoriesClient(SPEC);

  /** Ids of the categories this test created, in creation order. */
  private final List<String> createdCategoryIds = new ArrayList<>();

  /**
   * Deletes the categories the finished test created (only an admin may do it), the last created
   * first: a child must go before its parent, otherwise the parent cannot be deleted (409). So a
   * test creates the future parent before the category it will move under it.
   * Cleanup problems are logged, not thrown: they must not turn a passed test into a failed one. A
   * category the test itself already deleted (404) is fine. A test that makes a product use its
   * category deletes the product itself first, for the same reason.
   */
  @AfterEach
  void deleteCreatedCategories() {
    if (createdCategoryIds.isEmpty()) {
      return;
    }
    try {
      String token = adminToken();
      for (int i = createdCategoryIds.size() - 1; i >= 0; i--) {
        String id = createdCategoryIds.get(i);
        int status = categories.delete(id, token).statusCode();
        if (status != 204 && status != 404) {
          LOG.warn("Cleanup: DELETE /categories/{} returned {}", id, status);
        }
      }
    } catch (RuntimeException e) {
      LOG.warn("Cleanup: could not delete categories {}", createdCategoryIds, e);
    }
  }

  /**
   * Creates a category as the admin, as a precondition of a test, and schedules its deletion.
   * Create a parent before its children.
   *
   * @param request category data
   * @return the created category
   */
  protected Category createCategory(CategoryRequest request) {
    Response response = categories.create(request, adminToken());
    assertThat(response.statusCode()).as("precondition: create a category").isEqualTo(201);
    Category created = response.as(Category.class);
    deleteAfterTest(created.id());
    return created;
  }

  /**
   * Schedules a category that the test created itself for deletion after the test. Register a
   * parent before its children.
   *
   * @param id id of the category
   */
  protected void deleteAfterTest(String id) {
    createdCategoryIds.add(id);
  }
}
