package api.productspecs;

import api.products.BaseProductsTest;
import api.model.requests.ProductSpecRequest;
import api.model.responses.ProductResponse;
import api.model.responses.ProductSpec;
import api.model.responses.ProductSpecName;
import helpers.ProductSpecRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the read endpoints of the product specifications: the specifications of a product,
 * one specification, and the list of all distinct specification names. All of them are public (no
 * token).
 *
 * <p>Every test adds specifications to a product it creates itself; the seeded products are not
 * touched. {@link BaseProductsTest} deletes the product afterwards, and its specifications go with
 * it.
 */
public class ProductSpecsReadTest extends BaseProductSpecsTest {

  private static final String NOT_FOUND = "Requested item not found";

  // ---------------------------------------------------------------- GET /products/{id}/specs

  /**
   * The list holds exactly the specifications that were added to the product.
   */
  @Test
  @DisplayName("GET /products/{id}/specs returns 200 and the specifications of the product")
  @Description("""
      1. Create a product and add two specifications to it.
      2. Request GET /products/{id}/specs.
      3. Verify the response status is 200.
      4. Verify the list holds exactly the two created specifications, each with its id, product
         id, name, value and unit.
      """)
  void getSpecsReturnsSpecsOfProductTest() {
    ProductResponse product = createOwnProduct();
    ProductSpec first = createSpec(product.id(), ProductSpecRequestFactory.valid());
    ProductSpec second = createSpec(product.id(), ProductSpecRequestFactory.validWithoutUnit());

    Response response = specs.getSpecs(product.id());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(ProductSpec[].class)))
        .containsExactlyInAnyOrder(first, second);
  }

  /**
   * The product details carry the same specifications as the dedicated endpoint.
   */
  @Test
  @DisplayName("GET /products/{id}/specs returns the same specifications as GET /products/{id}")
  @Description("""
      1. Create a product and add two specifications to it.
      2. Request GET /products/{id}/specs and GET /products/{id}.
      3. Verify both responses have status 200.
      4. Verify the 'specs' of the product equal the list of the specifications endpoint.
      """)
  void getSpecsMatchesProductDetailsTest() {
    ProductResponse product = createOwnProduct();
    createSpec(product.id(), ProductSpecRequestFactory.valid());
    createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response specsResponse = specs.getSpecs(product.id());
    Response productResponse = products.getProduct(product.id());

    assertThat(specsResponse.statusCode()).isEqualTo(200);
    assertThat(productResponse.statusCode()).isEqualTo(200);
    assertThat(productResponse.as(ProductResponse.class).specs())
        .containsExactlyInAnyOrderElementsOf(List.of(specsResponse.as(ProductSpec[].class)));
  }

  /**
   * A product that has no specifications gets an empty list, not an error.
   */
  @Test
  @DisplayName("GET /products/{id}/specs returns 200 and an empty list for a product without specs")
  @Description("""
      1. Create a product and add no specifications.
      2. Request GET /products/{id}/specs.
      3. Verify the response status is 200 and the list is empty.
      """)
  void getSpecsOfProductWithoutSpecsIsEmptyTest() {
    ProductResponse product = createOwnProduct();

    Response response = specs.getSpecs(product.id());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(ProductSpec[].class)).isEmpty();
  }

  // ---------------------------------------------------------------- GET /products/{id}/specs/{specId}

  /**
   * One specification comes back with everything that was stored.
   */
  @Test
  @DisplayName("GET /products/{id}/specs/{specId} returns 200 and the specification")
  @Description("""
      1. Create a product and add a specification to it.
      2. Request GET /products/{id}/specs/{specId}.
      3. Verify the response status is 200.
      4. Verify id, product id, name, value and unit equal the created specification.
      """)
  void getSpecReturnsSpecTest() {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response response = specs.getSpec(product.id(), created.id());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(ProductSpec.class)).isEqualTo(created);
  }

  /**
   * An id that no specification has is answered with 404 and a message.
   */
  @Test
  @DisplayName("GET /products/{id}/specs/{specId} returns 404 for an unknown specification")
  @Description("""
      1. Create a product.
      2. Request GET /products/{id}/specs/<id that does not exist>.
      3. Verify the response status is 404.
      4. Verify the message is "Requested item not found".
      """)
  void getUnknownSpecReturns404Test() {
    ProductResponse product = createOwnProduct();

    Response response = specs.getSpec(product.id(), "no-such-spec");

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND);
  }

  /**
   * A specification is reachable only under the product it belongs to.
   */
  @Test
  @DisplayName("GET /products/{id}/specs/{specId} returns 404 for a specification of another product")
  @Description("""
      1. Create two products and add a specification to the first one.
      2. Request that specification under the second product's URL.
      3. Verify the response status is 404 and the message is "Requested item not found".
      4. Verify it is still readable under its own product (status 200).
      """)
  void getSpecOfAnotherProductReturns404Test() {
    ProductResponse owner = createOwnProduct();
    ProductResponse other = createOwnProduct();
    ProductSpec spec = createSpec(owner.id(), ProductSpecRequestFactory.valid());

    Response response = specs.getSpec(other.id(), spec.id());

    assertThat(response.statusCode()).isEqualTo(404);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND),
        () -> assertThat(specs.getSpec(owner.id(), spec.id()).statusCode()).isEqualTo(200));
  }

  // ---------------------------------------------------------------- GET /product-specs/names

  /**
   * The names list has one entry per name, in alphabetical order, each with its values.
   */
  @Test
  @DisplayName("GET /product-specs/names returns 200 and distinct names in alphabetical order")
  @Description("""
      1. Request GET /product-specs/names.
      2. Verify the response status is 200 and the list is not empty.
      3. Verify every entry has a name and at least one value.
      4. Verify no name appears twice.
      5. Verify the names are sorted alphabetically, ignoring case.
      """)
  void getSpecNamesReturnsDistinctSortedNamesTest() {
    Response response = specs.getSpecNames();

    assertThat(response.statusCode()).isEqualTo(200);
    List<ProductSpecName> names = List.of(response.as(ProductSpecName[].class));
    assertAll(
        () -> assertThat(names).isNotEmpty().allSatisfy(entry -> {
          assertThat(entry.name()).isNotBlank();
          assertThat(entry.values()).isNotEmpty();
        }),
        () -> assertThat(names).extracting(ProductSpecName::name)
            .doesNotHaveDuplicates()
            .isSortedAccordingTo(String.CASE_INSENSITIVE_ORDER));
  }

  /**
   * Specifications with the same name are one entry that lists each value once.
   */
  @Test
  @DisplayName("GET /product-specs/names groups the values of one name without repeating them")
  @Description("""
      1. Create two products and add specifications with one unique name: value "a" and "b" to
         the first product, value "a" again to the second (all with unit mm).
      2. Request GET /product-specs/names.
      3. Verify the response status is 200 and the unique name appears exactly once.
      4. Verify its values are "a" and "b", each once, and its unit is mm.
      """)
  void getSpecNamesGroupsValuesOfOneNameTest() {
    String name = ProductSpecRequestFactory.uniqueName();
    ProductSpecRequest request = ProductSpecRequestFactory.valid().withSpecName(name);
    createSpec(createOwnProduct().id(), request.withSpecValue("a"));
    ProductResponse second = createOwnProduct();
    createSpec(second.id(), request.withSpecValue("b"));
    createSpec(second.id(), request.withSpecValue("a"));

    Response response = specs.getSpecNames();

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(ProductSpecName[].class)))
        .filteredOn(entry -> name.equals(entry.name()))
        .singleElement()
        .satisfies(entry -> {
          assertThat(entry.values()).containsExactlyInAnyOrder("a", "b");
          assertThat(entry.unit()).isEqualTo("mm");
        });
  }

  /**
   * A name disappears from the list when its last specification is deleted.
   */
  @Test
  @DisplayName("GET /product-specs/names no longer lists a name after its specification is deleted")
  @Description("""
      1. Create a product and add a specification with a unique name.
      2. Request GET /product-specs/names and verify the unique name is listed.
      3. Delete the specification as the admin and verify the response status is 204.
      4. Request GET /product-specs/names again and verify the unique name is gone.
      """)
  void getSpecNamesDropsDeletedSpecTest() {
    ProductResponse product = createOwnProduct();
    ProductSpec spec = createSpec(product.id(), ProductSpecRequestFactory.valid());
    assertThat(namesOf(specs.getSpecNames())).contains(spec.specName());

    int deleteStatus = specs.delete(product.id(), spec.id(), adminToken()).statusCode();

    assertAll(
        () -> assertThat(deleteStatus).isEqualTo(204),
        () -> assertThat(namesOf(specs.getSpecNames())).doesNotContain(spec.specName()));
  }

  // ---------------------------------------------------------------- helpers

  private static List<String> namesOf(Response response) {
    return List.of(response.as(ProductSpecName[].class)).stream()
        .map(ProductSpecName::name)
        .toList();
  }
}
