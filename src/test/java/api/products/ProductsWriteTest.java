package api.products;

import api.model.requests.ProductPatchRequest;
import api.model.requests.ProductRequest;
import api.model.responses.ProductResponse;
import helpers.ProductRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static helpers.ProductRequestFactory.MAX_DESCRIPTION_LENGTH;
import static helpers.ProductRequestFactory.MAX_NAME_LENGTH;
import static helpers.ProductRequestFactory.ofLength;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the write endpoints of {@code /products}: {@code POST} (create), {@code PUT} (replace),
 * {@code PATCH} (change some fields) and {@code DELETE} (admin only).
 *
 * <p>Every test creates its own product and never touches the seeded ones;
 * {@link BaseProductsTest} deletes what a test created. Write requests carry the admin token, as
 * the API is meant to be used.
 *
 * <p>Known stand defect: {@code POST}, {@code PUT} and {@code PATCH} check no token at all (only
 * {@code DELETE} does). The tests that expect the correct 401 are {@link Disabled} with the bug
 * named; enable them when the stand is fixed.
 */
public class ProductsWriteTest extends BaseProductsTest {

  private static final String NOT_FOUND = "Requested item not found";
  private static final String UNAUTHORIZED_BUG =
      "BUG: the stand accepts the request without a token (expected 401)";

  // ---------------------------------------------------------------- POST /products

  /**
   * A valid product is created, the response echoes the data, and the product is readable.
   */
  @Test
  @DisplayName("POST /products returns 201 and the created product")
  @Description("""
      1. Build a valid product request with a unique name, price and the references of a
         catalogue product.
      2. Send POST /products with the admin token.
      3. Verify the response status is 201.
      4. Verify the body: name, description, price, flags, category, brand and image equal the
         request; 'id' is generated.
      5. Read the product with GET /products/{id} and verify it exists with the same name.
      """)
  void createProductReturnsCreatedProductTest() {
    ProductRequest request = ProductRequestFactory.valid(catalogueProduct());

    Response response = products.create(request, adminToken());

    assertThat(response.statusCode()).isEqualTo(201);
    ProductResponse created = response.as(ProductResponse.class);
    deleteAfterTest(created.id());
    assertAll(
        () -> assertThat(created.id()).isNotBlank(),
        () -> assertThat(created.name()).isEqualTo(request.name()),
        () -> assertThat(created.description()).isEqualTo(request.description()),
        () -> assertThat(created.price()).isEqualTo(request.price()),
        () -> assertThat(created.locationOffer()).isEqualTo(request.locationOffer()),
        () -> assertThat(created.rental()).isEqualTo(request.rental()),
        () -> assertThat(created.category().id()).isEqualTo(request.categoryId()),
        () -> assertThat(created.brand().id()).isEqualTo(request.brandId()),
        () -> assertThat(created.productImage().id()).isEqualTo(request.productImageId()));

    Response read = products.getProduct(created.id());
    assertThat(read.statusCode()).isEqualTo(200);
    assertThat(read.as(ProductResponse.class).name()).isEqualTo(request.name());
  }

  /**
   * The description is optional.
   */
  @Test
  @DisplayName("POST /products returns 201 for a product without a description")
  @Description("""
      1. Build a valid product request and leave the description out.
      2. Send POST /products with the admin token.
      3. Verify the response status is 201.
      4. Verify the created product has the requested name and no description.
      """)
  void createProductWithoutDescriptionTest() {
    ProductRequest request = ProductRequestFactory.validWithoutDescription(catalogueProduct());

    Response response = products.create(request, adminToken());

    assertThat(response.statusCode()).isEqualTo(201);
    ProductResponse created = response.as(ProductResponse.class);
    deleteAfterTest(created.id());
    assertAll(
        () -> assertThat(created.name()).isEqualTo(request.name()),
        () -> assertThat(created.description()).isNull());
  }

  /**
   * The longest name and description the API accepts are stored.
   *
   * @param caseName what is at its limit, shown in the test name
   * @param change   turns a valid request into the boundary case
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("acceptedBoundaries")
  @DisplayName("POST /products returns 201 for values at their length limit")
  @Description("""
      1. Take a valid product request and set one field to its maximum length (the case under
         test).
      2. Send POST /products with the admin token.
      3. Verify the response status is 201.
      """)
  void createProductAtLengthLimitTest(String caseName, UnaryOperator<ProductRequest> change) {
    ProductRequest request = change.apply(ProductRequestFactory.valid(catalogueProduct()));

    Response response = products.create(request, adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).isEqualTo(201);
  }

  static Stream<Arguments> acceptedBoundaries() {
    return Stream.of(
        Arguments.of("name has 120 characters",
            (UnaryOperator<ProductRequest>) r -> r.withName(ofLength(MAX_NAME_LENGTH))),
        Arguments.of("description has 1250 characters",
            (UnaryOperator<ProductRequest>) r ->
                r.withDescription(ofLength(MAX_DESCRIPTION_LENGTH))));
  }

  /**
   * Invalid product data is rejected with 422, and the error body names exactly the offending
   * field.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param change     turns a valid request into the invalid one
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidProducts")
  @DisplayName("POST /products returns 422 for invalid data")
  @Description("""
      1. Take a valid product request and make one field invalid (the case under test).
      2. Send POST /products with the admin token.
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      """)
  void createProductWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<ProductRequest> change, String errorField) {
    ProductRequest request = change.apply(ProductRequestFactory.valid(catalogueProduct()));

    Response response = products.create(request, adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField)).isNotEmpty());
  }

  static Stream<Arguments> invalidProducts() {
    return Stream.of(
        invalid("name is null", r -> r.withName(null), "name"),
        invalid("name is empty", r -> r.withName(""), "name"),
        invalid("name has 121 characters", r -> r.withName(ofLength(MAX_NAME_LENGTH + 1)), "name"),
        invalid("name has a subscript character", r -> r.withName("H₂O"), "name"),
        invalid("description is empty", r -> r.withDescription(""), "description"),
        invalid("description has 1251 characters",
            r -> r.withDescription(ofLength(MAX_DESCRIPTION_LENGTH + 1)), "description"),
        invalid("price is null", r -> r.withPrice(null), "price"),
        invalid("category_id is null", r -> r.withCategoryId(null), "category_id"),
        invalid("brand_id is null", r -> r.withBrandId(null), "brand_id"),
        invalid("is_location_offer is null", r -> r.withLocationOffer(null), "is_location_offer"),
        invalid("is_rental is null", r -> r.withRental(null), "is_rental"),
        invalid("product_image_id is null", r -> r.withProductImageId(null), "product_image_id"));
  }

  /**
   * Creating a product needs an admin; the stand does not check it and answers 201.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("POST /products returns 401 without a token")
  @Description("""
      1. Build a valid product request.
      2. Send POST /products without a token.
      3. Verify the response status is 401.
      """)
  void createProductWithoutTokenReturns401Test() {
    Response response = products.create(ProductRequestFactory.valid(catalogueProduct()), null);

    registerIfCreated(response);
    assertThat(response.statusCode()).isEqualTo(401);
  }

  // ---------------------------------------------------------------- PUT /products/{id}

  /**
   * A full update replaces every field of the product.
   */
  @Test
  @DisplayName("PUT /products/{id} returns 200 and replaces the product data")
  @Description("""
      1. Create a product through the API.
      2. Send PUT /products/{id} with the admin token and a new name, description, price and
         location offer flag.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the product with GET /products/{id} and verify it has the new values.
      5. Verify its category, brand and image did not change.
      """)
  void updateProductReplacesDataTest() {
    ProductRequest original = ProductRequestFactory.valid(catalogueProduct());
    ProductResponse created = createProduct(original);
    ProductRequest changed = original
        .withName(ProductRequestFactory.uniqueName() + " Spanner")
        .withDescription("Updated by an API test")
        .withPrice(150.5)
        .withLocationOffer(true);

    Response response = products.update(created.id(), changed, adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).isTrue();
    ProductResponse read = products.getProduct(created.id()).as(ProductResponse.class);
    assertAll(
        () -> assertThat(read.name()).isEqualTo(changed.name()),
        () -> assertThat(read.description()).isEqualTo(changed.description()),
        () -> assertThat(read.price()).isEqualTo(changed.price()),
        () -> assertThat(read.locationOffer()).isTrue(),
        () -> assertThat(read.category().id()).isEqualTo(original.categoryId()),
        () -> assertThat(read.brand().id()).isEqualTo(original.brandId()),
        () -> assertThat(read.productImage().id()).isEqualTo(original.productImageId()));
  }

  /**
   * Updating a product that does not exist is answered with 404.
   */
  @Test
  @DisplayName("PUT /products/{id} returns 404 for an unknown id")
  @Description("""
      1. Send PUT /products/<id that does not exist> with a valid body and the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void updateUnknownProductReturns404Test() {
    Response response = products.update("no-such-product",
        ProductRequestFactory.valid(catalogueProduct()), adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND);
  }

  /**
   * Updating a product needs an admin; the stand does not check it and answers 200.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("PUT /products/{id} returns 401 without a token")
  @Description("""
      1. Create a product through the API.
      2. Send PUT /products/{id} with a new name and without a token.
      3. Verify the response status is 401.
      4. Verify the product still has its old name.
      """)
  void updateProductWithoutTokenReturns401Test() {
    ProductRequest original = ProductRequestFactory.valid(catalogueProduct());
    ProductResponse created = createProduct(original);

    Response response = products.update(created.id(),
        original.withName(ProductRequestFactory.uniqueName()), null);

    assertAll(
        () -> assertThat(response.statusCode()).isEqualTo(401),
        () -> assertThat(products.getProduct(created.id()).as(ProductResponse.class).name())
            .isEqualTo(original.name()));
  }

  // ---------------------------------------------------------------- PATCH /products/{id}

  /**
   * A partial update changes the price and leaves everything else as it was.
   */
  @Test
  @DisplayName("PATCH /products/{id} changes only the price")
  @Description("""
      1. Create a product through the API.
      2. Send PATCH /products/{id} with the admin token and only a new price.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the product and verify the price is new while name, description and flags are
         unchanged.
      """)
  void patchChangesOnlyPriceTest() {
    ProductRequest original = ProductRequestFactory.valid(catalogueProduct());
    ProductResponse created = createProduct(original);

    Response response = products.patch(created.id(), ProductPatchRequest.ofPrice(150.5),
        adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).isTrue();
    ProductResponse read = products.getProduct(created.id()).as(ProductResponse.class);
    assertAll(
        () -> assertThat(read.price()).isEqualTo(150.5),
        () -> assertThat(read.name()).isEqualTo(original.name()),
        () -> assertThat(read.description()).isEqualTo(original.description()),
        () -> assertThat(read.locationOffer()).isEqualTo(original.locationOffer()),
        () -> assertThat(read.rental()).isEqualTo(original.rental()));
  }

  /**
   * A partial update changes the name and leaves everything else as it was.
   */
  @Test
  @DisplayName("PATCH /products/{id} changes only the name")
  @Description("""
      1. Create a product through the API.
      2. Send PATCH /products/{id} with the admin token and only a new name.
      3. Verify the response status is 200.
      4. Read the product and verify the name is new while the price and description are
         unchanged.
      """)
  void patchChangesOnlyNameTest() {
    ProductRequest original = ProductRequestFactory.valid(catalogueProduct());
    ProductResponse created = createProduct(original);
    String newName = ProductRequestFactory.uniqueName() + " Spanner";

    Response response = products.patch(created.id(), ProductPatchRequest.ofName(newName),
        adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    ProductResponse read = products.getProduct(created.id()).as(ProductResponse.class);
    assertAll(
        () -> assertThat(read.name()).isEqualTo(newName),
        () -> assertThat(read.price()).isEqualTo(original.price()),
        () -> assertThat(read.description()).isEqualTo(original.description()));
  }

  /**
   * Invalid values are rejected with 422 and the product keeps its data.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param changes    the invalid partial update
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidPatches")
  @DisplayName("PATCH /products/{id} returns 422 for invalid data")
  @Description("""
      1. Create a product through the API.
      2. Send PATCH /products/{id} with the admin token and one invalid value (the case under
         test).
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      5. Read the product and verify its name did not change.
      """)
  void patchWithInvalidDataReturns422Test(
      String caseName, ProductPatchRequest changes, String errorField) {
    ProductRequest original = ProductRequestFactory.valid(catalogueProduct());
    ProductResponse created = createProduct(original);

    Response response = products.patch(created.id(), changes, adminToken());

    assertThat(response.statusCode()).isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField)).isNotEmpty(),
        () -> assertThat(products.getProduct(created.id()).as(ProductResponse.class).name())
            .isEqualTo(original.name()));
  }

  static Stream<Arguments> invalidPatches() {
    return Stream.of(
        Arguments.of("name has 121 characters",
            ProductPatchRequest.ofName(ofLength(MAX_NAME_LENGTH + 1)), "name"),
        Arguments.of("name has a subscript character",
            ProductPatchRequest.ofName("H₂O"), "name"),
        Arguments.of("description has 1251 characters",
            ProductPatchRequest.ofDescription(ofLength(MAX_DESCRIPTION_LENGTH + 1)),
            "description"));
  }

  /**
   * Patching a product that does not exist is answered with 404.
   */
  @Test
  @DisplayName("PATCH /products/{id} returns 404 for an unknown id")
  @Description("""
      1. Send PATCH /products/<id that does not exist> with a new price and the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void patchUnknownProductReturns404Test() {
    Response response = products.patch("no-such-product", ProductPatchRequest.ofPrice(150.5),
        adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND);
  }

  /**
   * Patching a product needs an admin; the stand does not check it and answers 200.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("PATCH /products/{id} returns 401 without a token")
  @Description("""
      1. Create a product through the API.
      2. Send PATCH /products/{id} with a new price and without a token.
      3. Verify the response status is 401.
      4. Verify the product still has its old price.
      """)
  void patchProductWithoutTokenReturns401Test() {
    ProductRequest original = ProductRequestFactory.valid(catalogueProduct());
    ProductResponse created = createProduct(original);

    Response response = products.patch(created.id(), ProductPatchRequest.ofPrice(150.5), null);

    assertAll(
        () -> assertThat(response.statusCode()).isEqualTo(401),
        () -> assertThat(products.getProduct(created.id()).as(ProductResponse.class).price())
            .isEqualTo(original.price()));
  }

  // ---------------------------------------------------------------- DELETE /products/{id}

  /**
   * An admin deletes a product: it is gone for readers and for a second delete.
   */
  @Test
  @DisplayName("DELETE /products/{id} returns 204 and removes the product")
  @Description("""
      1. Create a product through the API.
      2. Send DELETE /products/{id} with the admin token.
      3. Verify the response status is 204 and the body is empty.
      4. Verify GET /products/{id} now returns 404.
      5. Send the same DELETE again and verify it returns 404 too.
      """)
  void deleteProductRemovesProductTest() {
    ProductResponse created = createProduct(ProductRequestFactory.valid(catalogueProduct()));
    String adminToken = adminToken();

    Response response = products.delete(created.id(), adminToken);

    assertThat(response.statusCode()).isEqualTo(204);
    assertAll(
        () -> assertThat(response.asString()).isEmpty(),
        () -> assertThat(products.getProduct(created.id()).statusCode()).isEqualTo(404));
    assertThat(products.delete(created.id(), adminToken).statusCode()).isEqualTo(404);
  }

  /**
   * A request without a valid token is not authenticated: 401, and the product stays.
   *
   * @param caseName what is wrong with the token, shown in the test name
   * @param token    the token to send, {@code null} for none
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("unauthenticatedTokens")
  @DisplayName("DELETE /products/{id} returns 401 without a valid token")
  @Description("""
      1. Create a product through the API.
      2. Send DELETE /products/{id} without a token or with an invalid one (the case under test).
      3. Verify the response status is 401 and the message is "Unauthorized".
      4. Verify the product still exists: GET /products/{id} returns 200.
      """)
  void deleteWithoutValidTokenReturns401Test(String caseName, String token) {
    ProductResponse created = createProduct(ProductRequestFactory.valid(catalogueProduct()));

    Response response = products.delete(created.id(), token);

    assertThat(response.statusCode()).isEqualTo(401);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized"),
        () -> assertThat(products.getProduct(created.id()).statusCode()).isEqualTo(200));
  }

  static Stream<Arguments> unauthenticatedTokens() {
    return Stream.of(
        Arguments.of("no token", null),
        Arguments.of("invalid token", "not-a-jwt"));
  }

  /**
   * A logged-in customer is not allowed to delete products: 403, and the product stays.
   */
  @Test
  @DisplayName("DELETE /products/{id} returns 403 for a customer")
  @Description("""
      1. Create a product through the API.
      2. Send DELETE /products/{id} with the customer token.
      3. Verify the response status is 403 and the message is "Forbidden".
      4. Verify the product still exists: GET /products/{id} returns 200.
      """)
  void deleteAsCustomerReturns403Test() {
    ProductResponse created = createProduct(ProductRequestFactory.valid(catalogueProduct()));

    Response response = products.delete(created.id(), customerToken());

    assertThat(response.statusCode()).isEqualTo(403);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).isEqualTo("Forbidden"),
        () -> assertThat(products.getProduct(created.id()).statusCode()).isEqualTo(200));
  }

  /**
   * Deleting a product that does not exist is answered with 404.
   */
  @Test
  @DisplayName("DELETE /products/{id} returns 404 for an unknown id")
  @Description("""
      1. Send DELETE /products/<id that does not exist> with the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void deleteUnknownProductReturns404Test() {
    Response response = products.delete("no-such-product", adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND);
  }

  // ---------------------------------------------------------------- helpers

  /** Schedules cleanup if the request unexpectedly created a product. */
  private void registerIfCreated(Response response) {
    if (response.statusCode() == 201) {
      deleteAfterTest(response.jsonPath().getString("id"));
    }
  }

  private static Arguments invalid(
      String caseName, UnaryOperator<ProductRequest> change, String errorField) {
    return Arguments.of(caseName, change, errorField);
  }
}
