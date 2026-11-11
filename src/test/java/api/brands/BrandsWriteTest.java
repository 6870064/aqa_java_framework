package api.brands;

import api.client.ProductsClient;
import api.model.requests.BrandPatchRequest;
import api.model.requests.BrandRequest;
import api.model.requests.ProductRequest;
import api.model.responses.Brand;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import helpers.BrandRequestFactory;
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

import static helpers.BrandRequestFactory.MAX_NAME_LENGTH;
import static helpers.BrandRequestFactory.MAX_SLUG_LENGTH;
import static helpers.BrandRequestFactory.ofLength;
import static helpers.BrandRequestFactory.slugOfLength;
import static helpers.BrandRequestFactory.uniqueWord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the write endpoints of {@code /brands}: {@code POST} (create), {@code PUT} (replace),
 * {@code PATCH} (change some fields) and {@code DELETE} (admin only).
 *
 * <p>Every test creates its own brand and never touches the seeded ones;
 * {@link BaseBrandsTest} deletes what a test created. Write requests carry the admin token, as the
 * API is meant to be used.
 *
 * <p>Known stand defects: {@code POST}, {@code PUT} and {@code PATCH} check no token at all (only
 * {@code DELETE} does), and {@code PATCH} with the brand's own slug is refused as a duplicate. The
 * tests that expect the correct behaviour are {@link Disabled} with the bug named; enable them
 * when the stand is fixed.
 */
public class BrandsWriteTest extends BaseBrandsTest {

  private static final String NOT_FOUND = "Requested item not found";
  private static final String UNAUTHORIZED_BUG =
      "BUG: the stand accepts the request without a token (expected 401)";

  // ---------------------------------------------------------------- POST /brands

  /**
   * A valid brand is created, the response echoes the data, and the brand is readable.
   */
  @Test
  @DisplayName("POST /brands returns 201 and the created brand")
  @Description("""
      1. Build a valid brand request with a unique name and slug.
      2. Send POST /brands with the admin token.
      3. Verify the response status is 201.
      4. Verify the body: name and slug equal the request; 'id' is generated.
      5. Read the brand with GET /brands/{id} and verify it exists with the same name and slug.
      """)
  void createBrandReturnsCreatedBrandTest() {
    BrandRequest request = BrandRequestFactory.valid();

    Response response = brands.create(request, adminToken());

    assertThat(response.statusCode()).as("create a brand").isEqualTo(201);
    Brand created = response.as(Brand.class);
    deleteAfterTest(created.id());
    assertAll(
        () -> assertThat(created.id()).as("id of the created brand").isNotBlank(),
        () -> assertThat(created.name())
            .as("name of the created brand")
            .isEqualTo(request.name()),
        () -> assertThat(created.slug())
            .as("slug of the created brand")
            .isEqualTo(request.slug()));

    Response read = brands.getBrand(created.id());
    assertThat(read.statusCode()).as("get the created brand").isEqualTo(200);
    assertThat(read.as(Brand.class)).as("the read brand").isEqualTo(created);
  }

  /**
   * Only the slug has to be unique; two brands may share a name.
   */
  @Test
  @DisplayName("POST /brands returns 201 for a name that another brand already has")
  @Description("""
      1. Create a brand with a unique name and slug.
      2. Send POST /brands with the same name and another unique slug.
      3. Verify the response status is 201.
      4. Verify the two brands have different ids.
      """)
  void createBrandWithTakenNameReturns201Test() {
    Brand first = createBrand(BrandRequestFactory.valid());

    Response response = brands.create(
        BrandRequestFactory.valid().withName(first.name()), adminToken());

    assertThat(response.statusCode()).as("create a brand with a taken name").isEqualTo(201);
    Brand second = response.as(Brand.class);
    deleteAfterTest(second.id());
    assertAll(
        () -> assertThat(second.name()).as("name of the second brand").isEqualTo(first.name()),
        () -> assertThat(second.id()).as("id of the second brand").isNotEqualTo(first.id()));
  }

  /**
   * The longest name and slug, and the allowed slug characters, are accepted.
   *
   * @param caseName what is special about the brand, shown in the test name
   * @param change   turns a valid request into the accepted case
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("acceptedBrands")
  @DisplayName("POST /brands returns 201 for values at their limit and for allowed characters")
  @Description("""
      1. Take a valid brand request and change one field (the case under test).
      2. Send POST /brands with the admin token.
      3. Verify the response status is 201.
      """)
  void createBrandWithAcceptedValuesTest(String caseName, UnaryOperator<BrandRequest> change) {
    BrandRequest request = change.apply(BrandRequestFactory.valid());

    Response response = brands.create(request, adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a brand (%s)", caseName).isEqualTo(201);
  }

  static Stream<Arguments> acceptedBrands() {
    return Stream.of(
        Arguments.of("name has 120 characters",
            (UnaryOperator<BrandRequest>) r -> r.withName(ofLength(MAX_NAME_LENGTH))),
        Arguments.of("slug has 120 characters",
            (UnaryOperator<BrandRequest>) r -> r.withSlug(slugOfLength(MAX_SLUG_LENGTH))),
        Arguments.of("slug has an underscore",
            (UnaryOperator<BrandRequest>) r -> r.withSlug(uniqueWord() + "_brand")),
        Arguments.of("slug has upper case letters",
            (UnaryOperator<BrandRequest>) r -> r.withSlug(uniqueWord().toUpperCase())));
  }

  /**
   * Invalid brand data is rejected with 422, and the error body names exactly the offending
   * field.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param change     turns a valid request into the invalid one
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidBrands")
  @DisplayName("POST /brands returns 422 for invalid data")
  @Description("""
      1. Take a valid brand request and make one field invalid (the case under test).
      2. Send POST /brands with the admin token.
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      """)
  void createBrandWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<BrandRequest> change, String errorField) {
    BrandRequest request = change.apply(BrandRequestFactory.valid());

    Response response = brands.create(request, adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a brand with invalid data (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField))
            .as("error messages of '%s'", errorField).isNotEmpty());
  }

  static Stream<Arguments> invalidBrands() {
    return Stream.of(
        invalid("name is null", r -> r.withName(null), "name"),
        invalid("name is empty", r -> r.withName(""), "name"),
        invalid("name has 121 characters", r -> r.withName(ofLength(MAX_NAME_LENGTH + 1)), "name"),
        invalid("name has a subscript character", r -> r.withName("H₂O"), "name"),
        invalid("slug is null", r -> r.withSlug(null), "slug"),
        invalid("slug is empty", r -> r.withSlug(""), "slug"),
        invalid("slug has 121 characters", r -> r.withSlug(ofLength(MAX_SLUG_LENGTH + 1)), "slug"),
        invalid("slug has a space", r -> r.withSlug("two words"), "slug"),
        invalid("slug has a non-ASCII letter", r -> r.withSlug(uniqueWord() + "é"), "slug"));
  }

  /**
   * A slug that another brand already has is refused with 409, not 422.
   */
  @Test
  @DisplayName("POST /brands returns 409 for a slug that is already taken")
  @Description("""
      1. Create a brand with a unique name and slug.
      2. Send POST /brands with another name and the same slug.
      3. Verify the response status is 409.
      4. Verify the first message of the 'slug' error says the brand already exists.
      """)
  void createBrandWithTakenSlugReturns409Test() {
    Brand first = createBrand(BrandRequestFactory.valid());

    Response response = brands.create(
        BrandRequestFactory.valid().withSlug(first.slug()), adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a brand with a taken slug").isEqualTo(409);
    assertThat(response.jsonPath().getString("slug[0]")).as("slug error message")
        .contains("already exists");
  }

  /**
   * Creating a brand needs an admin; the stand does not check it and answers 201.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("POST /brands returns 401 without a token")
  @Description("""
      1. Build a valid brand request.
      2. Send POST /brands without a token.
      3. Verify the response status is 401.
      """)
  void createBrandWithoutTokenReturns401Test() {
    Response response = brands.create(BrandRequestFactory.valid(), null);

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a brand without a token").isEqualTo(401);
  }

  // ---------------------------------------------------------------- PUT /brands/{id}

  /**
   * A full update replaces the name and the slug of the brand.
   */
  @Test
  @DisplayName("PUT /brands/{id} returns 200 and replaces the brand data")
  @Description("""
      1. Create a brand through the API.
      2. Send PUT /brands/{id} with the admin token and a new name and slug.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the brand with GET /brands/{id} and verify it has the new name and slug.
      """)
  void updateBrandReplacesDataTest() {
    Brand created = createBrand(BrandRequestFactory.valid());
    BrandRequest changed = BrandRequestFactory.valid();

    Response response = brands.update(created.id(), changed, adminToken());

    assertThat(response.statusCode()).as("replace the brand").isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).as("'success' flag").isTrue();
    Brand read = brands.getBrand(created.id()).as(Brand.class);
    assertAll(
        () -> assertThat(read.name()).as("name after the replace").isEqualTo(changed.name()),
        () -> assertThat(read.slug()).as("slug after the replace").isEqualTo(changed.slug()));
  }

  /**
   * Invalid values are rejected with 422 and the brand keeps its data.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param change     turns a valid request into the invalid one
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidUpdates")
  @DisplayName("PUT /brands/{id} returns 422 for invalid data")
  @Description("""
      1. Create a brand through the API.
      2. Send PUT /brands/{id} with the admin token and one invalid field (the case under test).
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      5. Read the brand and verify it did not change.
      """)
  void updateBrandWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<BrandRequest> change, String errorField) {
    Brand created = createBrand(BrandRequestFactory.valid());
    BrandRequest request = change.apply(BrandRequestFactory.valid());

    Response response = brands.update(created.id(), request, adminToken());

    assertThat(response.statusCode()).as("replace the brand with invalid data (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField))
            .as("error messages of '%s'", errorField).isNotEmpty(),
        () -> assertThat(brands.getBrand(created.id()).as(Brand.class))
            .as("brand after the rejected replace")
            .isEqualTo(created));
  }

  static Stream<Arguments> invalidUpdates() {
    return Stream.of(
        invalid("name has 121 characters", r -> r.withName(ofLength(MAX_NAME_LENGTH + 1)), "name"),
        invalid("name is null", r -> r.withName(null), "name"),
        invalid("slug has a space", r -> r.withSlug("two words"), "slug"));
  }

  /**
   * A slug of another brand cannot be taken over; the API answers 409 and keeps the brand.
   */
  @Test
  @DisplayName("PUT /brands/{id} returns 409 for a slug that another brand has")
  @Description("""
      1. Create two brands with unique names and slugs.
      2. Send PUT /brands/{id of the first} with a new name and the slug of the second.
      3. Verify the response status is 409.
      4. Read the first brand and verify it did not change.
      """)
  void updateBrandWithTakenSlugReturns409Test() {
    Brand first = createBrand(BrandRequestFactory.valid());
    Brand second = createBrand(BrandRequestFactory.valid());

    Response response = brands.update(first.id(),
        BrandRequestFactory.valid().withSlug(second.slug()), adminToken());

    assertAll(
        () -> assertThat(response.statusCode())
            .as("replace the brand with a taken slug")
            .isEqualTo(409),
        () -> assertThat(brands.getBrand(first.id()).as(Brand.class))
            .as("brand after the rejected replace")
            .isEqualTo(first));
  }

  /**
   * Updating a brand that does not exist is answered with 404.
   */
  @Test
  @DisplayName("PUT /brands/{id} returns 404 for an unknown id")
  @Description("""
      1. Send PUT /brands/<id that does not exist> with a valid body and the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void updateUnknownBrandReturns404Test() {
    Response response = brands.update("no-such-brand", BrandRequestFactory.valid(), adminToken());

    assertThat(response.statusCode()).as("replace an unknown brand").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  /**
   * Updating a brand needs an admin; the stand does not check it and answers 200.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("PUT /brands/{id} returns 401 without a token")
  @Description("""
      1. Create a brand through the API.
      2. Send PUT /brands/{id} with a new name and slug and without a token.
      3. Verify the response status is 401.
      4. Read the brand and verify it did not change.
      """)
  void updateBrandWithoutTokenReturns401Test() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.update(created.id(), BrandRequestFactory.valid(), null);

    assertAll(
        () -> assertThat(response.statusCode())
            .as("replace the brand without a token")
            .isEqualTo(401),
        () -> assertThat(brands.getBrand(created.id()).as(Brand.class))
            .as("brand after the rejected replace")
            .isEqualTo(created));
  }

  // ---------------------------------------------------------------- PATCH /brands/{id}

  /**
   * A partial update changes the name and leaves the slug as it was.
   */
  @Test
  @DisplayName("PATCH /brands/{id} changes only the name")
  @Description("""
      1. Create a brand through the API.
      2. Send PATCH /brands/{id} with the admin token and only a new name.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the brand and verify the name is new and the slug is unchanged.
      """)
  void patchChangesOnlyNameTest() {
    Brand created = createBrand(BrandRequestFactory.valid());
    String newName = uniqueWord() + " Renamed";

    Response response = brands.patch(created.id(), BrandPatchRequest.ofName(newName),
        adminToken());

    assertThat(response.statusCode()).as("patch the name").isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).as("'success' flag").isTrue();
    Brand read = brands.getBrand(created.id()).as(Brand.class);
    assertAll(
        () -> assertThat(read.name()).as("name after the patch").isEqualTo(newName),
        () -> assertThat(read.slug())
            .as("slug after the patch (unchanged)")
            .isEqualTo(created.slug()));
  }

  /**
   * A partial update changes the slug and leaves the name as it was.
   */
  @Test
  @DisplayName("PATCH /brands/{id} changes only the slug")
  @Description("""
      1. Create a brand through the API.
      2. Send PATCH /brands/{id} with the admin token and only a new unique slug.
      3. Verify the response status is 200.
      4. Read the brand and verify the slug is new and the name is unchanged.
      """)
  void patchChangesOnlySlugTest() {
    Brand created = createBrand(BrandRequestFactory.valid());
    String newSlug = uniqueWord();

    Response response = brands.patch(created.id(), BrandPatchRequest.ofSlug(newSlug),
        adminToken());

    assertThat(response.statusCode()).as("patch the slug").isEqualTo(200);
    Brand read = brands.getBrand(created.id()).as(Brand.class);
    assertAll(
        () -> assertThat(read.slug()).as("slug after the patch").isEqualTo(newSlug),
        () -> assertThat(read.name())
            .as("name after the patch (unchanged)")
            .isEqualTo(created.name()));
  }

  /**
   * Invalid values are rejected with 422 and the brand keeps its data.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param changes    the invalid partial update
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidPatches")
  @DisplayName("PATCH /brands/{id} returns 422 for invalid data")
  @Description("""
      1. Create a brand through the API.
      2. Send PATCH /brands/{id} with the admin token and one invalid value (the case under test).
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      5. Read the brand and verify it did not change.
      """)
  void patchWithInvalidDataReturns422Test(
      String caseName, BrandPatchRequest changes, String errorField) {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.patch(created.id(), changes, adminToken());

    assertThat(response.statusCode()).as("patch the brand with invalid data (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField))
            .as("error messages of '%s'", errorField).isNotEmpty(),
        () -> assertThat(brands.getBrand(created.id()).as(Brand.class))
            .as("brand after the rejected patch")
            .isEqualTo(created));
  }

  static Stream<Arguments> invalidPatches() {
    return Stream.of(
        Arguments.of("name has 121 characters",
            BrandPatchRequest.ofName(ofLength(MAX_NAME_LENGTH + 1)), "name"),
        Arguments.of("name has a subscript character",
            BrandPatchRequest.ofName("H₂O"), "name"),
        Arguments.of("slug has a space", BrandPatchRequest.ofSlug("two words"), "slug"),
        Arguments.of("slug has 121 characters",
            BrandPatchRequest.ofSlug(ofLength(MAX_SLUG_LENGTH + 1)), "slug"));
  }

  /**
   * A slug of another brand cannot be taken over: 409 with a message on the slug.
   */
  @Test
  @DisplayName("PATCH /brands/{id} returns 409 for a slug that another brand has")
  @Description("""
      1. Create two brands with unique names and slugs.
      2. Send PATCH /brands/{id of the first} with the slug of the second.
      3. Verify the response status is 409.
      4. Verify the first message of the 'slug' error says the brand already exists.
      5. Read the first brand and verify it did not change.
      """)
  void patchWithTakenSlugReturns409Test() {
    Brand first = createBrand(BrandRequestFactory.valid());
    Brand second = createBrand(BrandRequestFactory.valid());

    Response response = brands.patch(first.id(), BrandPatchRequest.ofSlug(second.slug()),
        adminToken());

    assertThat(response.statusCode()).as("patch the brand with a taken slug").isEqualTo(409);
    assertAll(
        () -> assertThat(response.jsonPath().getString("slug[0]")).as("slug error message")
            .contains("already exists"),
        () -> assertThat(brands.getBrand(first.id()).as(Brand.class))
            .as("brand after the rejected patch")
            .isEqualTo(first));
  }

  /**
   * Sending the slug a brand already has changes nothing and should succeed; the stand treats it
   * as a duplicate.
   */
  @Test
  @Disabled("BUG: PATCH with the brand's own slug returns 409 instead of 200")
  @DisplayName("PATCH /brands/{id} returns 200 for the slug the brand already has")
  @Description("""
      1. Create a brand through the API.
      2. Send PATCH /brands/{id} with the admin token and the slug the brand already has.
      3. Verify the response status is 200.
      """)
  void patchWithOwnSlugReturns200Test() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.patch(created.id(), BrandPatchRequest.ofSlug(created.slug()),
        adminToken());

    assertThat(response.statusCode()).as("patch the brand with its own slug").isEqualTo(200);
  }

  /**
   * Patching a brand that does not exist is answered with 404.
   */
  @Test
  @DisplayName("PATCH /brands/{id} returns 404 for an unknown id")
  @Description("""
      1. Send PATCH /brands/<id that does not exist> with a new name and the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void patchUnknownBrandReturns404Test() {
    Response response = brands.patch("no-such-brand", BrandPatchRequest.ofName("Any name"),
        adminToken());

    assertThat(response.statusCode()).as("patch an unknown brand").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  /**
   * Patching a brand needs an admin; the stand does not check it and answers 200.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("PATCH /brands/{id} returns 401 without a token")
  @Description("""
      1. Create a brand through the API.
      2. Send PATCH /brands/{id} with a new name and without a token.
      3. Verify the response status is 401.
      4. Read the brand and verify it did not change.
      """)
  void patchBrandWithoutTokenReturns401Test() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.patch(created.id(), BrandPatchRequest.ofName("Any name"), null);

    assertAll(
        () -> assertThat(response.statusCode())
            .as("patch the brand without a token")
            .isEqualTo(401),
        () -> assertThat(brands.getBrand(created.id()).as(Brand.class))
            .as("brand after the rejected patch")
            .isEqualTo(created));
  }

  // ---------------------------------------------------------------- DELETE /brands/{id}

  /**
   * An admin deletes a brand: it is gone for readers and for a second delete.
   */
  @Test
  @DisplayName("DELETE /brands/{id} returns 204 and removes the brand")
  @Description("""
      1. Create a brand through the API.
      2. Send DELETE /brands/{id} with the admin token.
      3. Verify the response status is 204 and the body is empty.
      4. Verify GET /brands/{id} now returns 404.
      5. Send the same DELETE again and verify it returns 404 too.
      """)
  void deleteBrandRemovesBrandTest() {
    Brand created = createBrand(BrandRequestFactory.valid());
    String adminToken = adminToken();

    Response response = brands.delete(created.id(), adminToken);

    assertThat(response.statusCode()).as("delete the brand").isEqualTo(204);
    assertAll(
        () -> assertThat(response.asString()).as("response body").isEmpty(),
        () -> assertThat(brands.getBrand(created.id()).statusCode()).as("get the deleted brand")
            .isEqualTo(404));
    assertThat(brands.delete(created.id(), adminToken).statusCode())
        .as("delete the brand again").isEqualTo(404);
  }

  /**
   * A request without a valid token is not authenticated: 401, and the brand stays.
   *
   * @param caseName what is wrong with the token, shown in the test name
   * @param token    the token to send, {@code null} for none
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("unauthenticatedTokens")
  @DisplayName("DELETE /brands/{id} returns 401 without a valid token")
  @Description("""
      1. Create a brand through the API.
      2. Send DELETE /brands/{id} without a token or with an invalid one (the case under test).
      3. Verify the response status is 401 and the message is "Unauthorized".
      4. Verify the brand still exists: GET /brands/{id} returns 200.
      """)
  void deleteWithoutValidTokenReturns401Test(String caseName, String token) {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.delete(created.id(), token);

    assertThat(response.statusCode()).as("delete the brand (%s)", caseName).isEqualTo(401);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).as("error message")
            .isEqualTo("Unauthorized"),
        () -> assertThat(brands.getBrand(created.id()).statusCode())
            .as("get the brand after the delete")
            .isEqualTo(200));
  }

  static Stream<Arguments> unauthenticatedTokens() {
    return Stream.of(
        Arguments.of("no token", null),
        Arguments.of("invalid token", "not-a-jwt"));
  }

  /**
   * A logged-in customer is not allowed to delete brands: 403, and the brand stays.
   */
  @Test
  @DisplayName("DELETE /brands/{id} returns 403 for a customer")
  @Description("""
      1. Create a brand through the API.
      2. Send DELETE /brands/{id} with the customer token.
      3. Verify the response status is 403 and the message is "Forbidden".
      4. Verify the brand still exists: GET /brands/{id} returns 200.
      """)
  void deleteAsCustomerReturns403Test() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.delete(created.id(), customerToken());

    assertThat(response.statusCode()).as("delete the brand as a customer").isEqualTo(403);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).as("error message")
            .isEqualTo("Forbidden"),
        () -> assertThat(brands.getBrand(created.id()).statusCode())
            .as("get the brand after the delete")
            .isEqualTo(200));
  }

  /**
   * Deleting a brand that does not exist is answered with 404.
   */
  @Test
  @DisplayName("DELETE /brands/{id} returns 404 for an unknown id")
  @Description("""
      1. Send DELETE /brands/<id that does not exist> with the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void deleteUnknownBrandReturns404Test() {
    Response response = brands.delete("no-such-brand", adminToken());

    assertThat(response.statusCode()).as("delete an unknown brand").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  /**
   * A brand that a product uses cannot be deleted: 409, and the brand stays.
   */
  @Test
  @DisplayName("DELETE /brands/{id} returns 409 for a brand that a product uses")
  @Description("""
      1. Create a brand through the API.
      2. Create a product that belongs to this brand.
      3. Send DELETE /brands/{id} with the admin token.
      4. Verify the response status is 409 and the message says the brand is used elsewhere.
      5. Verify the brand still exists: GET /brands/{id} returns 200.
      6. Delete the product (so that the brand can be cleaned up).
      """)
  void deleteBrandUsedByProductReturns409Test() {
    Brand created = createBrand(BrandRequestFactory.valid());
    ProductsClient products = new ProductsClient(SPEC);
    String adminToken = adminToken();
    ProductRequest productRequest = ProductRequestFactory.valid(catalogueProduct(products))
        .withBrandId(created.id());
    Response productResponse = products.create(productRequest, adminToken);
    assertThat(productResponse.statusCode()).as("precondition: create a product").isEqualTo(201);
    String productId = productResponse.as(ProductResponse.class).id();

    try {
      Response response = brands.delete(created.id(), adminToken);

      assertThat(response.statusCode()).as("delete a brand used by a product").isEqualTo(409);
      assertThat(response.jsonPath().getString("message")).as("error message")
          .contains("used elsewhere");
      assertThat(brands.getBrand(created.id()).statusCode()).as("get the brand after the delete")
          .isEqualTo(200);
    } finally {
      products.delete(productId, adminToken);
    }
  }

  // ---------------------------------------------------------------- helpers

  /** Schedules cleanup if the request unexpectedly created a brand. */
  private void registerIfCreated(Response response) {
    if (response.statusCode() == 201) {
      deleteAfterTest(response.jsonPath().getString("id"));
    }
  }

  /** A seeded product whose category and image the test product reuses. */
  private static ProductResponse catalogueProduct(ProductsClient products) {
    ProductPage page = products.getProducts(1).as(ProductPage.class);
    assertThat(page.data()).as("seeded catalogue is not empty").isNotEmpty();
    return page.data().get(0);
  }

  private static Arguments invalid(
      String caseName, UnaryOperator<BrandRequest> change, String errorField) {
    return Arguments.of(caseName, change, errorField);
  }
}
