package api.productspecs;

import api.products.BaseProductsTest;
import api.client.ProductSpecsClient;
import api.model.requests.ProductSpecRequest;
import api.model.responses.ProductResponse;
import api.model.responses.ProductSpec;
import helpers.ProductRequestFactory;
import io.restassured.response.Response;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for the product specification API tests.
 *
 * <p>Specifications are always added to a product the test creates itself, never to a seeded one.
 * {@link BaseProductsTest} deletes that product after the test, and the API deletes the
 * specifications of a deleted product with it, so no separate cleanup is needed.
 */
public abstract class BaseProductSpecsTest extends BaseProductsTest {

  /** Client of the specification endpoints. */
  protected final ProductSpecsClient specs = new ProductSpecsClient(SPEC);

  /**
   * Creates a product with a unique name as the admin, as a precondition of a test.
   *
   * @return the created product
   */
  protected ProductResponse createOwnProduct() {
    return createProduct(ProductRequestFactory.valid(catalogueProduct()));
  }

  /**
   * Adds a specification to a product as the admin, as a precondition of a test.
   *
   * @param productId id of a product the test created
   * @param request   specification data
   * @return the created specification
   */
  protected ProductSpec createSpec(String productId, ProductSpecRequest request) {
    Response response = specs.create(productId, request, adminToken());
    assertThat(response.statusCode()).as("precondition: create a specification").isEqualTo(201);
    return response.as(ProductSpec.class);
  }
}
