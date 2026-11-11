package api.productspecs;

import api.products.BaseProductsTest;
import api.model.requests.ProductSpecRequest;
import api.model.requests.ProductSpecUpdateRequest;
import api.model.responses.ProductResponse;
import api.model.responses.ProductSpec;
import api.model.responses.ProductSpecName;
import helpers.ProductSpecRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static helpers.ProductSpecRequestFactory.MAX_NAME_LENGTH;
import static helpers.ProductSpecRequestFactory.MAX_UNIT_LENGTH;
import static helpers.ProductSpecRequestFactory.MAX_VALUE_LENGTH;
import static helpers.ProductSpecRequestFactory.nameOfLength;
import static helpers.ProductSpecRequestFactory.ofLength;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the write endpoints of the product specifications: {@code POST} (add), {@code PUT}
 * (change) and {@code DELETE}. All three need a logged-in user.
 *
 * <p>Every test adds specifications to a product it creates itself; {@link BaseProductsTest}
 * deletes the product afterwards, and its specifications go with it. Write requests carry the
 * admin token, as the API is meant to be used.
 *
 * <p>Known stand defects: a customer (not an admin) may add, change and delete specifications,
 * and adding one to an unknown product answers 500. The tests that expect the correct answer are
 * {@link Disabled} with the bug named; enable them when the stand is fixed.
 */
public class ProductSpecsWriteTest extends BaseProductSpecsTest {

  private static final String NOT_FOUND = "Requested item not found";
  private static final String CUSTOMER_BUG =
      "BUG: the stand lets a customer change product specs (expected 403)";

  // ---------------------------------------------------------------- POST /products/{id}/specs

  /**
   * A valid specification is added, the response echoes the data, and it is readable.
   */
  @Test
  @DisplayName("POST /products/{id}/specs returns 201 and the created specification")
  @Description("""
      1. Create a product.
      2. Send POST /products/{id}/specs with the admin token and a unique name, value 42 and
         unit mm.
      3. Verify the response status is 201.
      4. Verify the body: product id is the product, name, value and unit equal the request,
         'id' is generated.
      5. Read it with GET /products/{id}/specs/{specId} and verify it equals the response body.
      """)
  void createSpecReturnsCreatedSpecTest() {
    ProductResponse product = createOwnProduct();
    ProductSpecRequest request = ProductSpecRequestFactory.valid();

    Response response = specs.create(product.id(), request, adminToken());

    assertThat(response.statusCode()).isEqualTo(201);
    ProductSpec created = response.as(ProductSpec.class);
    assertAll(
        () -> assertThat(created.id()).isNotBlank(),
        () -> assertThat(created.productId()).isEqualTo(product.id()),
        () -> assertThat(created.specName()).isEqualTo(request.specName()),
        () -> assertThat(created.specValue()).isEqualTo(request.specValue()),
        () -> assertThat(created.specUnit()).isEqualTo(request.specUnit()),
        () -> assertThat(specs.getSpec(product.id(), created.id()).as(ProductSpec.class))
            .isEqualTo(created));
  }

  /**
   * The unit is optional.
   */
  @Test
  @DisplayName("POST /products/{id}/specs returns 201 for a specification without a unit")
  @Description("""
      1. Create a product.
      2. Send POST /products/{id}/specs with the admin token, leaving the unit out.
      3. Verify the response status is 201.
      4. Verify the created specification has the requested name and value and no unit.
      """)
  void createSpecWithoutUnitTest() {
    ProductResponse product = createOwnProduct();
    ProductSpecRequest request = ProductSpecRequestFactory.validWithoutUnit();

    Response response = specs.create(product.id(), request, adminToken());

    assertThat(response.statusCode()).isEqualTo(201);
    ProductSpec created = response.as(ProductSpec.class);
    assertAll(
        () -> assertThat(created.specName()).isEqualTo(request.specName()),
        () -> assertThat(created.specValue()).isEqualTo(request.specValue()),
        () -> assertThat(created.specUnit()).isNull());
  }

  /**
   * An empty unit is stored as no unit.
   */
  @Test
  @DisplayName("POST /products/{id}/specs stores an empty unit as no unit")
  @Description("""
      1. Create a product.
      2. Send POST /products/{id}/specs with the admin token and an empty unit "".
      3. Verify the response status is 201 and the unit in the body is null.
      """)
  void createSpecWithEmptyUnitStoresNoUnitTest() {
    ProductResponse product = createOwnProduct();

    Response response = specs.create(product.id(),
        ProductSpecRequestFactory.valid().withSpecUnit(""), adminToken());

    assertThat(response.statusCode()).isEqualTo(201);
    assertThat(response.as(ProductSpec.class).specUnit()).isNull();
  }

  /**
   * The longest name, value and unit the API accepts are stored.
   *
   * @param caseName what is at its limit, shown in the test name
   * @param change   turns a valid request into the boundary case
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("acceptedBoundaries")
  @DisplayName("POST /products/{id}/specs returns 201 for values at their length limit")
  @Description("""
      1. Create a product.
      2. Take a valid specification request and set one field to its maximum length (the case
         under test).
      3. Send POST /products/{id}/specs with the admin token.
      4. Verify the response status is 201.
      """)
  void createSpecAtLengthLimitTest(String caseName, UnaryOperator<ProductSpecRequest> change) {
    ProductResponse product = createOwnProduct();

    Response response = specs.create(product.id(),
        change.apply(ProductSpecRequestFactory.valid()), adminToken());

    assertThat(response.statusCode()).isEqualTo(201);
  }

  static Stream<Arguments> acceptedBoundaries() {
    return Stream.of(
        Arguments.of("name has 100 characters",
            (UnaryOperator<ProductSpecRequest>) r ->
                r.withSpecName(nameOfLength(MAX_NAME_LENGTH))),
        Arguments.of("value has 255 characters",
            (UnaryOperator<ProductSpecRequest>) r ->
                r.withSpecValue(ofLength(MAX_VALUE_LENGTH))),
        Arguments.of("unit has 30 characters",
            (UnaryOperator<ProductSpecRequest>) r ->
                r.withSpecUnit(ofLength(MAX_UNIT_LENGTH))));
  }

  /**
   * Invalid data is rejected with 422, and the error body names exactly the offending field.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param change     turns a valid request into the invalid one
   * @param errorField the only field expected in the {@code errors} object
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidSpecs")
  @DisplayName("POST /products/{id}/specs returns 422 for invalid data")
  @Description("""
      1. Create a product.
      2. Take a valid specification request and make one field invalid (the case under test).
      3. Send POST /products/{id}/specs with the admin token.
      4. Verify the response status is 422.
      5. Verify 'errors' has exactly one key: the invalid field, with at least one message.
      6. Verify the product still has no specifications.
      """)
  void createSpecWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<ProductSpecRequest> change, String errorField) {
    ProductResponse product = createOwnProduct();

    Response response = specs.create(product.id(),
        change.apply(ProductSpecRequestFactory.valid()), adminToken());

    assertThat(response.statusCode()).isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("errors")).containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList("errors." + errorField)).isNotEmpty(),
        () -> assertThat(specs.getSpecs(product.id()).as(ProductSpec[].class)).isEmpty());
  }

  static Stream<Arguments> invalidSpecs() {
    return Stream.of(
        invalid("spec_name is null", r -> r.withSpecName(null), "spec_name"),
        invalid("spec_name is empty", r -> r.withSpecName(""), "spec_name"),
        invalid("spec_name has 101 characters",
            r -> r.withSpecName(ofLength(MAX_NAME_LENGTH + 1)), "spec_name"),
        invalid("spec_value is null", r -> r.withSpecValue(null), "spec_value"),
        invalid("spec_value is empty", r -> r.withSpecValue(""), "spec_value"),
        invalid("spec_value has 256 characters",
            r -> r.withSpecValue(ofLength(MAX_VALUE_LENGTH + 1)), "spec_value"),
        invalid("spec_unit has 31 characters",
            r -> r.withSpecUnit(ofLength(MAX_UNIT_LENGTH + 1)), "spec_unit"));
  }

  /**
   * Adding a specification needs a logged-in user; without a valid token nothing is added.
   *
   * @param caseName what is wrong with the token, shown in the test name
   * @param token    the token to send, {@code null} for none
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("unauthenticatedTokens")
  @DisplayName("POST /products/{id}/specs returns 401 without a valid token")
  @Description("""
      1. Create a product.
      2. Send POST /products/{id}/specs without a token or with an invalid one (the case under
         test).
      3. Verify the response status is 401 and the message is "Unauthorized".
      4. Verify the product still has no specifications.
      """)
  void createSpecWithoutValidTokenReturns401Test(String caseName, String token) {
    ProductResponse product = createOwnProduct();

    Response response = specs.create(product.id(), ProductSpecRequestFactory.valid(), token);

    assertThat(response.statusCode()).isEqualTo(401);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized"),
        () -> assertThat(specs.getSpecs(product.id()).as(ProductSpec[].class)).isEmpty());
  }

  /**
   * Only an admin should change the catalogue; the stand lets a customer add a specification
   * (201).
   */
  @Test
  @Disabled(CUSTOMER_BUG)
  @DisplayName("POST /products/{id}/specs returns 403 for a customer")
  @Description("""
      1. Create a product.
      2. Send POST /products/{id}/specs with the customer token.
      3. Verify the response status is 403.
      4. Verify the product still has no specifications.
      """)
  void createSpecAsCustomerReturns403Test() {
    ProductResponse product = createOwnProduct();

    Response response = specs.create(product.id(), ProductSpecRequestFactory.valid(),
        customerToken());

    assertAll(
        () -> assertThat(response.statusCode()).isEqualTo(403),
        () -> assertThat(specs.getSpecs(product.id()).as(ProductSpec[].class)).isEmpty());
  }

  /**
   * Adding a specification to a product that does not exist should be a 404; the stand answers
   * 500.
   */
  @Test
  @Disabled("BUG: POST /products/{unknown id}/specs returns 500 instead of 404")
  @DisplayName("POST /products/{id}/specs returns 404 for an unknown product")
  @Description("""
      1. Send POST /products/<id that does not exist>/specs with the admin token and a valid body.
      2. Verify the response status is 404.
      """)
  void createSpecForUnknownProductReturns404Test() {
    Response response = specs.create("no-such-product", ProductSpecRequestFactory.valid(),
        adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
  }

  // ---------------------------------------------------------------- PUT /products/{id}/specs/{specId}

  /**
   * Sending all three fields replaces them.
   */
  @Test
  @DisplayName("PUT /products/{id}/specs/{specId} returns 200 and replaces name, value and unit")
  @Description("""
      1. Create a product and add a specification to it.
      2. Send PUT /products/{id}/specs/{specId} with the admin token and a new name, value and
         unit.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the specification and verify it has the new name, value and unit, and still belongs
         to the same product.
      """)
  void updateSpecReplacesFieldsTest() {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());
    ProductSpecUpdateRequest request = new ProductSpecUpdateRequest(
        ProductSpecRequestFactory.uniqueName(), "7", "cm");

    Response response = specs.update(product.id(), created.id(), request, adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).isTrue();
    ProductSpec read = specs.getSpec(product.id(), created.id()).as(ProductSpec.class);
    assertAll(
        () -> assertThat(read.specName()).isEqualTo(request.specName()),
        () -> assertThat(read.specValue()).isEqualTo("7"),
        () -> assertThat(read.specUnit()).isEqualTo("cm"),
        () -> assertThat(read.productId()).isEqualTo(product.id()));
  }

  /**
   * Fields that are not sent keep their value.
   */
  @Test
  @DisplayName("PUT /products/{id}/specs/{specId} changes only the fields that are sent")
  @Description("""
      1. Create a product and add a specification to it.
      2. Send PUT /products/{id}/specs/{specId} with the admin token and only a new value.
      3. Verify the response status is 200.
      4. Read the specification and verify the value is new while the name and unit are
         unchanged.
      """)
  void updateSpecChangesOnlySentFieldsTest() {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response response = specs.update(product.id(), created.id(),
        ProductSpecUpdateRequest.ofValue("43"), adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    ProductSpec read = specs.getSpec(product.id(), created.id()).as(ProductSpec.class);
    assertAll(
        () -> assertThat(read.specValue()).isEqualTo("43"),
        () -> assertThat(read.specName()).isEqualTo(created.specName()),
        () -> assertThat(read.specUnit()).isEqualTo(created.specUnit()));
  }

  /**
   * Invalid values are rejected with 422 and the specification keeps its data.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param request    the invalid update
   * @param errorField the only field expected in the {@code errors} object
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidUpdates")
  @DisplayName("PUT /products/{id}/specs/{specId} returns 422 for invalid data")
  @Description("""
      1. Create a product and add a specification to it.
      2. Send PUT /products/{id}/specs/{specId} with the admin token and one invalid value (the
         case under test).
      3. Verify the response status is 422.
      4. Verify 'errors' has exactly one key: the invalid field, with at least one message.
      5. Read the specification and verify it did not change.
      """)
  void updateSpecWithInvalidDataReturns422Test(
      String caseName, ProductSpecUpdateRequest request, String errorField) {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response response = specs.update(product.id(), created.id(), request, adminToken());

    assertThat(response.statusCode()).isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("errors")).containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList("errors." + errorField)).isNotEmpty(),
        () -> assertThat(specs.getSpec(product.id(), created.id()).as(ProductSpec.class))
            .isEqualTo(created));
  }

  static Stream<Arguments> invalidUpdates() {
    return Stream.of(
        Arguments.of("spec_name is empty", ProductSpecUpdateRequest.ofName(""), "spec_name"),
        Arguments.of("spec_name has 101 characters",
            ProductSpecUpdateRequest.ofName(ofLength(MAX_NAME_LENGTH + 1)), "spec_name"),
        Arguments.of("spec_value is empty", ProductSpecUpdateRequest.ofValue(""), "spec_value"),
        Arguments.of("spec_value has 256 characters",
            ProductSpecUpdateRequest.ofValue(ofLength(MAX_VALUE_LENGTH + 1)), "spec_value"),
        Arguments.of("spec_unit has 31 characters",
            ProductSpecUpdateRequest.ofUnit(ofLength(MAX_UNIT_LENGTH + 1)), "spec_unit"));
  }

  /**
   * Changing an unknown specification is answered with 404.
   */
  @Test
  @DisplayName("PUT /products/{id}/specs/{specId} returns 404 for an unknown specification")
  @Description("""
      1. Create a product.
      2. Send PUT /products/{id}/specs/<id that does not exist> with the admin token.
      3. Verify the response status is 404.
      4. Verify the message is "Requested item not found".
      """)
  void updateUnknownSpecReturns404Test() {
    ProductResponse product = createOwnProduct();

    Response response = specs.update(product.id(), "no-such-spec",
        ProductSpecUpdateRequest.ofValue("1"), adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND);
  }

  /**
   * A specification can be changed only under the product it belongs to.
   */
  @Test
  @DisplayName("PUT /products/{id}/specs/{specId} returns 404 for a specification of another product")
  @Description("""
      1. Create two products and add a specification to the first one.
      2. Send PUT with a new value for that specification under the second product's URL.
      3. Verify the response status is 404 and the message is "Requested item not found".
      4. Read the specification under its own product and verify it did not change.
      """)
  void updateSpecOfAnotherProductReturns404Test() {
    ProductResponse owner = createOwnProduct();
    ProductResponse other = createOwnProduct();
    ProductSpec created = createSpec(owner.id(), ProductSpecRequestFactory.valid());

    Response response = specs.update(other.id(), created.id(),
        ProductSpecUpdateRequest.ofValue("hijacked"), adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND),
        () -> assertThat(specs.getSpec(owner.id(), created.id()).as(ProductSpec.class))
            .isEqualTo(created));
  }

  /**
   * Changing a specification needs a logged-in user; without a valid token nothing changes.
   *
   * @param caseName what is wrong with the token, shown in the test name
   * @param token    the token to send, {@code null} for none
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("unauthenticatedTokens")
  @DisplayName("PUT /products/{id}/specs/{specId} returns 401 without a valid token")
  @Description("""
      1. Create a product and add a specification to it.
      2. Send PUT /products/{id}/specs/{specId} with a new value, without a token or with an
         invalid one (the case under test).
      3. Verify the response status is 401 and the message is "Unauthorized".
      4. Read the specification and verify it did not change.
      """)
  void updateSpecWithoutValidTokenReturns401Test(String caseName, String token) {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response response = specs.update(product.id(), created.id(),
        ProductSpecUpdateRequest.ofValue("hijacked"), token);

    assertThat(response.statusCode()).isEqualTo(401);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized"),
        () -> assertThat(specs.getSpec(product.id(), created.id()).as(ProductSpec.class))
            .isEqualTo(created));
  }

  /**
   * Only an admin should change the catalogue; the stand lets a customer change a specification
   * (200, applied).
   */
  @Test
  @Disabled(CUSTOMER_BUG)
  @DisplayName("PUT /products/{id}/specs/{specId} returns 403 for a customer")
  @Description("""
      1. Create a product and add a specification to it.
      2. Send PUT /products/{id}/specs/{specId} with a new value and the customer token.
      3. Verify the response status is 403.
      4. Read the specification and verify it did not change.
      """)
  void updateSpecAsCustomerReturns403Test() {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response response = specs.update(product.id(), created.id(),
        ProductSpecUpdateRequest.ofValue("hijacked"), customerToken());

    assertAll(
        () -> assertThat(response.statusCode()).isEqualTo(403),
        () -> assertThat(specs.getSpec(product.id(), created.id()).as(ProductSpec.class))
            .isEqualTo(created));
  }

  // ---------------------------------------------------------------- DELETE /products/{id}/specs/{specId}

  /**
   * An admin deletes a specification: it is gone for readers.
   */
  @Test
  @DisplayName("DELETE /products/{id}/specs/{specId} returns 204 and removes the specification")
  @Description("""
      1. Create a product and add a specification to it.
      2. Send DELETE /products/{id}/specs/{specId} with the admin token.
      3. Verify the response status is 204 and the body is empty.
      4. Verify GET /products/{id}/specs/{specId} now returns 404.
      5. Verify the list of the product's specifications is empty.
      """)
  void deleteSpecRemovesSpecTest() {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response response = specs.delete(product.id(), created.id(), adminToken());

    assertThat(response.statusCode()).isEqualTo(204);
    assertAll(
        () -> assertThat(response.asString()).isEmpty(),
        () -> assertThat(specs.getSpec(product.id(), created.id()).statusCode()).isEqualTo(404),
        () -> assertThat(specs.getSpecs(product.id()).as(ProductSpec[].class)).isEmpty());
  }

  /**
   * A request without a valid token is not authenticated: 401, and the specification stays.
   *
   * @param caseName what is wrong with the token, shown in the test name
   * @param token    the token to send, {@code null} for none
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("unauthenticatedTokens")
  @DisplayName("DELETE /products/{id}/specs/{specId} returns 401 without a valid token")
  @Description("""
      1. Create a product and add a specification to it.
      2. Send DELETE /products/{id}/specs/{specId} without a token or with an invalid one (the
         case under test).
      3. Verify the response status is 401 and the message is "Unauthorized".
      4. Verify the specification still exists: GET returns it unchanged.
      """)
  void deleteSpecWithoutValidTokenReturns401Test(String caseName, String token) {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response response = specs.delete(product.id(), created.id(), token);

    assertThat(response.statusCode()).isEqualTo(401);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized"),
        () -> assertThat(specs.getSpec(product.id(), created.id()).as(ProductSpec.class))
            .isEqualTo(created));
  }

  /**
   * Only an admin should change the catalogue; the stand lets a customer delete a specification
   * (204, really deleted).
   */
  @Test
  @Disabled(CUSTOMER_BUG)
  @DisplayName("DELETE /products/{id}/specs/{specId} returns 403 for a customer")
  @Description("""
      1. Create a product and add a specification to it.
      2. Send DELETE /products/{id}/specs/{specId} with the customer token.
      3. Verify the response status is 403.
      4. Verify the specification still exists: GET returns it unchanged.
      """)
  void deleteSpecAsCustomerReturns403Test() {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    Response response = specs.delete(product.id(), created.id(), customerToken());

    assertAll(
        () -> assertThat(response.statusCode()).isEqualTo(403),
        () -> assertThat(specs.getSpec(product.id(), created.id()).as(ProductSpec.class))
            .isEqualTo(created));
  }

  /**
   * Deleting through another product's URL must not delete the specification. The status is not
   * checked on purpose: the stand answers 204 for it, as for any unknown specification, which is
   * not part of the contract.
   */
  @Test
  @DisplayName("DELETE /products/{id}/specs/{specId} keeps a specification of another product")
  @Description("""
      1. Create two products and add a specification to the first one.
      2. Send DELETE for that specification under the second product's URL with the admin token.
      3. Verify the specification still exists under its own product: GET returns it unchanged.
      """)
  void deleteSpecOfAnotherProductKeepsSpecTest() {
    ProductResponse owner = createOwnProduct();
    ProductResponse other = createOwnProduct();
    ProductSpec created = createSpec(owner.id(), ProductSpecRequestFactory.valid());

    specs.delete(other.id(), created.id(), adminToken());

    Response read = specs.getSpec(owner.id(), created.id());
    assertThat(read.statusCode()).isEqualTo(200);
    assertThat(read.as(ProductSpec.class)).isEqualTo(created);
  }

  /**
   * Deleting a product takes its specifications with it.
   */
  @Test
  @DisplayName("DELETE /products/{id} deletes the specifications of the product")
  @Description("""
      1. Create a product and add a specification with a unique name to it.
      2. Delete the product as the admin and verify the response status is 204.
      3. Verify the specification is gone: GET /products/{id}/specs/{specId} returns 404.
      4. Verify the unique name no longer appears in GET /product-specs/names.
      """)
  void deleteProductDeletesItsSpecsTest() {
    ProductResponse product = createOwnProduct();
    ProductSpec created = createSpec(product.id(), ProductSpecRequestFactory.valid());

    int deleteStatus = products.delete(product.id(), adminToken()).statusCode();

    assertAll(
        () -> assertThat(deleteStatus).isEqualTo(204),
        () -> assertThat(specs.getSpec(product.id(), created.id()).statusCode()).isEqualTo(404),
        () -> assertThat(List.of(specs.getSpecNames().as(ProductSpecName[].class)))
            .extracting(ProductSpecName::name)
            .doesNotContain(created.specName()));
  }

  // ---------------------------------------------------------------- shared case sources

  static Stream<Arguments> unauthenticatedTokens() {
    return Stream.of(
        Arguments.of("no token", null),
        Arguments.of("invalid token", "not-a-jwt"));
  }

  private static Arguments invalid(
      String caseName, UnaryOperator<ProductSpecRequest> change, String errorField) {
    return Arguments.of(caseName, change, errorField);
  }
}
