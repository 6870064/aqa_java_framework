package api.categories;

import api.client.ProductsClient;
import api.model.requests.CategoryPatchRequest;
import api.model.requests.CategoryRequest;
import api.model.requests.ProductRequest;
import api.model.responses.Category;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import helpers.CategoryRequestFactory;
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

import static helpers.CategoryRequestFactory.MAX_NAME_LENGTH;
import static helpers.CategoryRequestFactory.MAX_SLUG_LENGTH;
import static helpers.CategoryRequestFactory.ofLength;
import static helpers.CategoryRequestFactory.slugOfLength;
import static helpers.CategoryRequestFactory.uniqueWord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the write endpoints of {@code /categories}: {@code POST} (create), {@code PUT}
 * (replace), {@code PATCH} (change some fields) and {@code DELETE} (admin only).
 *
 * <p>Every test creates its own categories and never touches the seeded ones;
 * {@link BaseCategoriesTest} deletes what a test created, children first. Write requests carry the
 * admin token, as the API is meant to be used.
 *
 * <p>Known stand defects: {@code POST}, {@code PUT} and {@code PATCH} check no token at all (only
 * {@code DELETE} does), an unknown {@code parent_id} gives 500, a category can be made its own
 * parent, and {@code PATCH} with the category's own slug is refused as a duplicate. The tests that
 * expect the correct behaviour are {@link Disabled} with the bug named; enable them when the stand
 * is fixed.
 */
public class CategoriesWriteTest extends BaseCategoriesTest {

  private static final String NOT_FOUND = "Requested item not found";
  private static final String UNAUTHORIZED_BUG =
      "BUG: the stand accepts the request without a token (expected 401)";

  // ---------------------------------------------------------------- POST /categories

  /**
   * A valid root category is created, the response echoes the data, and the category is readable.
   */
  @Test
  @DisplayName("POST /categories returns 201 and the created category")
  @Description("""
      1. Build a valid category request with a unique name and slug and no parent.
      2. Send POST /categories with the admin token.
      3. Verify the response status is 201.
      4. Verify the body: name and slug equal the request; 'id' is generated.
      5. Read the category with GET /categories/tree/{id} and verify the same name and slug, no
         parent and no sub categories.
      """)
  void createCategoryReturnsCreatedCategoryTest() {
    CategoryRequest request = CategoryRequestFactory.valid();

    Response response = categories.create(request, adminToken());

    assertThat(response.statusCode()).as("create a category").isEqualTo(201);
    Category created = response.as(Category.class);
    deleteAfterTest(created.id());
    assertAll(
        () -> assertThat(created.id()).as("id of the created category").isNotBlank(),
        () -> assertThat(created.name())
            .as("name of the created category")
            .isEqualTo(request.name()),
        () -> assertThat(created.slug())
            .as("slug of the created category")
            .isEqualTo(request.slug()));

    Response read = categories.getCategoryTree(created.id());
    assertThat(read.statusCode()).as("get the created category").isEqualTo(200);
    Category found = read.as(Category.class);
    assertAll(
        () -> assertThat(found.name()).as("name of the read category").isEqualTo(request.name()),
        () -> assertThat(found.slug()).as("slug of the read category").isEqualTo(request.slug()),
        () -> assertThat(found.parentId()).as("parent of the read category").isNull(),
        () -> assertThat(found.subCategories()).as("children of the read category").isEmpty());
  }

  /**
   * A category created with a parent is a child of it.
   */
  @Test
  @DisplayName("POST /categories returns 201 for a child category")
  @Description("""
      1. Create a root category through the API.
      2. Send POST /categories with the admin token and the root as parent_id.
      3. Verify the response status is 201 and the body has the root as parent_id.
      4. Read the root with GET /categories/tree/{id} and verify the new category is its only
         sub category.
      """)
  void createChildCategoryTest() {
    Category root = createCategory(CategoryRequestFactory.valid());

    Response response = categories.create(
        CategoryRequestFactory.valid().withParentId(root.id()), adminToken());

    assertThat(response.statusCode()).as("create a child category").isEqualTo(201);
    Category child = response.as(Category.class);
    deleteAfterTest(child.id());
    assertAll(
        () -> assertThat(child.parentId()).as("parent of the child").isEqualTo(root.id()),
        () -> assertThat(categories.getCategoryTree(root.id()).as(Category.class).subCategories())
            .as("children of the root")
            .extracting(Category::id).containsExactly(child.id()));
  }

  /**
   * Only the slug has to be unique; two categories may share a name.
   */
  @Test
  @DisplayName("POST /categories returns 201 for a name that another category already has")
  @Description("""
      1. Create a category with a unique name and slug.
      2. Send POST /categories with the same name and another unique slug.
      3. Verify the response status is 201.
      4. Verify the two categories have different ids.
      """)
  void createCategoryWithTakenNameReturns201Test() {
    Category first = createCategory(CategoryRequestFactory.valid());

    Response response = categories.create(
        CategoryRequestFactory.valid().withName(first.name()), adminToken());

    assertThat(response.statusCode()).as("create a category with a taken name").isEqualTo(201);
    Category second = response.as(Category.class);
    deleteAfterTest(second.id());
    assertAll(
        () -> assertThat(second.name()).as("name of the second category").isEqualTo(first.name()),
        () -> assertThat(second.id()).as("id of the second category").isNotEqualTo(first.id()));
  }

  /**
   * The longest name and slug, and the allowed slug characters, are accepted.
   *
   * @param caseName what is special about the category, shown in the test name
   * @param change   turns a valid request into the accepted case
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("acceptedCategories")
  @DisplayName("POST /categories returns 201 for values at their limit and for allowed characters")
  @Description("""
      1. Take a valid category request and change one field (the case under test).
      2. Send POST /categories with the admin token.
      3. Verify the response status is 201.
      """)
  void createCategoryWithAcceptedValuesTest(String caseName, UnaryOperator<CategoryRequest> change) {
    CategoryRequest request = change.apply(CategoryRequestFactory.valid());

    Response response = categories.create(request, adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a category (%s)", caseName).isEqualTo(201);
  }

  static Stream<Arguments> acceptedCategories() {
    return Stream.of(
        Arguments.of("name has 120 characters",
            (UnaryOperator<CategoryRequest>) r -> r.withName(ofLength(MAX_NAME_LENGTH))),
        Arguments.of("slug has 120 characters",
            (UnaryOperator<CategoryRequest>) r -> r.withSlug(slugOfLength(MAX_SLUG_LENGTH))),
        Arguments.of("slug has an underscore",
            (UnaryOperator<CategoryRequest>) r -> r.withSlug(uniqueWord() + "_tools")),
        Arguments.of("slug has upper case letters",
            (UnaryOperator<CategoryRequest>) r -> r.withSlug(uniqueWord().toUpperCase())));
  }

  /**
   * Invalid category data is rejected with 422, and the error body names exactly the offending
   * field.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param change     turns a valid request into the invalid one
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidCategories")
  @DisplayName("POST /categories returns 422 for invalid data")
  @Description("""
      1. Take a valid category request and make one field invalid (the case under test).
      2. Send POST /categories with the admin token.
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      """)
  void createCategoryWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<CategoryRequest> change, String errorField) {
    CategoryRequest request = change.apply(CategoryRequestFactory.valid());

    Response response = categories.create(request, adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a category with invalid data (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField))
            .as("error messages of '%s'", errorField).isNotEmpty());
  }

  static Stream<Arguments> invalidCategories() {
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
   * A slug that another category already has is refused with 409, not 422.
   */
  @Test
  @DisplayName("POST /categories returns 409 for a slug that is already taken")
  @Description("""
      1. Create a category with a unique name and slug.
      2. Send POST /categories with another name and the same slug.
      3. Verify the response status is 409.
      4. Verify the first message of the 'slug' error says the category already exists.
      """)
  void createCategoryWithTakenSlugReturns409Test() {
    Category first = createCategory(CategoryRequestFactory.valid());

    Response response = categories.create(
        CategoryRequestFactory.valid().withSlug(first.slug()), adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a category with a taken slug").isEqualTo(409);
    assertThat(response.jsonPath().getString("slug[0]")).as("slug error message")
        .contains("already exists");
  }

  /**
   * A parent that does not exist is a client error; the stand answers 500.
   */
  @Test
  @Disabled("BUG: POST /categories with an unknown parent_id returns 500 instead of a 4xx")
  @DisplayName("POST /categories returns a client error for an unknown parent_id")
  @Description("""
      1. Build a valid category request with a parent_id that does not exist.
      2. Send POST /categories with the admin token.
      3. Verify the response status is a client error (4xx), not 500.
      """)
  void createCategoryWithUnknownParentReturns4xxTest() {
    Response response = categories.create(
        CategoryRequestFactory.valid().withParentId("no-such-category"), adminToken());

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a category with an unknown parent")
        .isBetween(400, 499);
  }

  /**
   * Creating a category needs an admin; the stand does not check it and answers 201.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("POST /categories returns 401 without a token")
  @Description("""
      1. Build a valid category request.
      2. Send POST /categories without a token.
      3. Verify the response status is 401.
      """)
  void createCategoryWithoutTokenReturns401Test() {
    Response response = categories.create(CategoryRequestFactory.valid(), null);

    registerIfCreated(response);
    assertThat(response.statusCode()).as("create a category without a token").isEqualTo(401);
  }

  // ---------------------------------------------------------------- PUT /categories/{id}

  /**
   * A full update replaces name, slug and parent.
   */
  @Test
  @DisplayName("PUT /categories/{id} returns 200 and replaces the category data")
  @Description("""
      1. Create a root category (the future parent) and a second root category through the API.
      2. Send PUT /categories/{id} for the second one with the admin token, a new name and slug,
         and the first one as parent.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the category with GET /categories/tree/{id} and verify the new name, slug and
         parent.
      """)
  void updateCategoryReplacesDataTest() {
    Category parent = createCategory(CategoryRequestFactory.valid());
    Category category = createCategory(CategoryRequestFactory.valid());
    CategoryRequest changed = CategoryRequestFactory.valid().withParentId(parent.id());

    Response response = categories.update(category.id(), changed, adminToken());

    assertThat(response.statusCode()).as("replace the category").isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).as("'success' flag").isTrue();
    Category read = categories.getCategoryTree(category.id()).as(Category.class);
    assertAll(
        () -> assertThat(read.name()).as("name after the replace").isEqualTo(changed.name()),
        () -> assertThat(read.slug()).as("slug after the replace").isEqualTo(changed.slug()),
        () -> assertThat(read.parentId()).as("parent after the replace").isEqualTo(parent.id()));
  }

  /**
   * Sending the slug a category already has is not a duplicate for {@code PUT}.
   */
  @Test
  @DisplayName("PUT /categories/{id} returns 200 for the slug the category already has")
  @Description("""
      1. Create a category through the API.
      2. Send PUT /categories/{id} with the admin token, a new name and the slug the category
         already has.
      3. Verify the response status is 200.
      4. Read the category and verify the new name and the same slug.
      """)
  void updateCategoryWithOwnSlugReturns200Test() {
    Category category = createCategory(CategoryRequestFactory.valid());
    CategoryRequest changed = CategoryRequestFactory.valid().withSlug(category.slug());

    Response response = categories.update(category.id(), changed, adminToken());

    assertThat(response.statusCode()).as("replace the category with its own slug")
        .isEqualTo(200);
    Category read = categories.getCategoryTree(category.id()).as(Category.class);
    assertAll(
        () -> assertThat(read.name()).as("name after the replace").isEqualTo(changed.name()),
        () -> assertThat(read.slug()).as("slug after the replace").isEqualTo(category.slug()));
  }

  /**
   * Invalid values are rejected with 422 and the category keeps its data.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param change     turns a valid request into the invalid one
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidUpdates")
  @DisplayName("PUT /categories/{id} returns 422 for invalid data")
  @Description("""
      1. Create a category through the API.
      2. Send PUT /categories/{id} with the admin token and one invalid field (the case under
         test).
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      5. Read the category and verify its name did not change.
      """)
  void updateCategoryWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<CategoryRequest> change, String errorField) {
    Category category = createCategory(CategoryRequestFactory.valid());

    Response response = categories.update(category.id(),
        change.apply(CategoryRequestFactory.valid()), adminToken());

    assertThat(response.statusCode()).as("replace the category with invalid data (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField))
            .as("error messages of '%s'", errorField).isNotEmpty(),
        () -> assertThat(categories.getCategoryTree(category.id()).as(Category.class).name())
            .as("name after the rejected replace")
            .isEqualTo(category.name()));
  }

  static Stream<Arguments> invalidUpdates() {
    return Stream.of(
        invalid("name has 121 characters", r -> r.withName(ofLength(MAX_NAME_LENGTH + 1)), "name"),
        invalid("name is null", r -> r.withName(null), "name"),
        invalid("slug has a space", r -> r.withSlug("two words"), "slug"));
  }

  /**
   * A slug of another category cannot be taken over; the API answers 409 and keeps the category.
   */
  @Test
  @DisplayName("PUT /categories/{id} returns 409 for a slug that another category has")
  @Description("""
      1. Create two categories through the API.
      2. Send PUT /categories/{id} for the second one with the admin token and the slug of the
         first one.
      3. Verify the response status is 409.
      4. Read the second category and verify it still has its own slug.
      """)
  void updateCategoryWithTakenSlugReturns409Test() {
    Category first = createCategory(CategoryRequestFactory.valid());
    Category second = createCategory(CategoryRequestFactory.valid());

    Response response = categories.update(second.id(),
        CategoryRequestFactory.valid().withSlug(first.slug()), adminToken());

    assertAll(
        () -> assertThat(response.statusCode()).as("replace the category with a taken slug")
            .isEqualTo(409),
        () -> assertThat(categories.getCategoryTree(second.id()).as(Category.class).slug())
            .as("slug after the rejected replace")
            .isEqualTo(second.slug()));
  }

  /**
   * Updating a category that does not exist is answered with 404.
   */
  @Test
  @DisplayName("PUT /categories/{id} returns 404 for an unknown id")
  @Description("""
      1. Send PUT /categories/<id that does not exist> with a valid body and the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void updateUnknownCategoryReturns404Test() {
    Response response = categories.update("no-such-category", CategoryRequestFactory.valid(),
        adminToken());

    assertThat(response.statusCode()).as("replace an unknown category").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  /**
   * Updating a category needs an admin; the stand does not check it and answers 200.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("PUT /categories/{id} returns 401 without a token")
  @Description("""
      1. Create a category through the API.
      2. Send PUT /categories/{id} with a new name and slug and without a token.
      3. Verify the response status is 401.
      4. Verify the category still has its old name.
      """)
  void updateCategoryWithoutTokenReturns401Test() {
    Category category = createCategory(CategoryRequestFactory.valid());

    Response response = categories.update(category.id(), CategoryRequestFactory.valid(), null);

    assertAll(
        () -> assertThat(response.statusCode()).as("replace the category without a token")
            .isEqualTo(401),
        () -> assertThat(categories.getCategoryTree(category.id()).as(Category.class).name())
            .as("name after the rejected replace")
            .isEqualTo(category.name()));
  }

  // ---------------------------------------------------------------- PATCH /categories/{id}

  /**
   * A partial update changes the name and leaves everything else as it was.
   */
  @Test
  @DisplayName("PATCH /categories/{id} changes only the name")
  @Description("""
      1. Create a category through the API.
      2. Send PATCH /categories/{id} with the admin token and only a new name.
      3. Verify the response status is 200 and the body is {"success": true}.
      4. Read the category and verify the name is new while the slug is unchanged.
      """)
  void patchChangesOnlyNameTest() {
    Category category = createCategory(CategoryRequestFactory.valid());
    String newName = uniqueWord() + " Renamed";

    Response response = categories.patch(category.id(), CategoryPatchRequest.ofName(newName),
        adminToken());

    assertThat(response.statusCode()).as("patch the name").isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).as("'success' flag").isTrue();
    Category read = categories.getCategoryTree(category.id()).as(Category.class);
    assertAll(
        () -> assertThat(read.name()).as("name after the patch").isEqualTo(newName),
        () -> assertThat(read.slug())
            .as("slug after the patch (unchanged)")
            .isEqualTo(category.slug()));
  }

  /**
   * A partial update changes the slug and leaves everything else as it was.
   */
  @Test
  @DisplayName("PATCH /categories/{id} changes only the slug")
  @Description("""
      1. Create a category through the API.
      2. Send PATCH /categories/{id} with the admin token and only a new unique slug.
      3. Verify the response status is 200.
      4. Read the category and verify the slug is new while the name is unchanged.
      """)
  void patchChangesOnlySlugTest() {
    Category category = createCategory(CategoryRequestFactory.valid());
    String newSlug = uniqueWord();

    Response response = categories.patch(category.id(), CategoryPatchRequest.ofSlug(newSlug),
        adminToken());

    assertThat(response.statusCode()).as("patch the slug").isEqualTo(200);
    Category read = categories.getCategoryTree(category.id()).as(Category.class);
    assertAll(
        () -> assertThat(read.slug()).as("slug after the patch").isEqualTo(newSlug),
        () -> assertThat(read.name())
            .as("name after the patch (unchanged)")
            .isEqualTo(category.name()));
  }

  /**
   * A partial update moves the category under another parent.
   */
  @Test
  @DisplayName("PATCH /categories/{id} moves the category under a new parent")
  @Description("""
      1. Create two root categories through the API: the future parent and the category.
      2. Send PATCH /categories/{id} for the category with the admin token and only the parent
         as parent_id.
      3. Verify the response status is 200.
      4. Read the category and verify its parent is the other one and its name and slug are
         unchanged.
      5. Read the parent and verify the category is its only sub category.
      """)
  void patchChangesOnlyParentTest() {
    Category parent = createCategory(CategoryRequestFactory.valid());
    Category category = createCategory(CategoryRequestFactory.valid());

    Response response = categories.patch(category.id(),
        CategoryPatchRequest.ofParentId(parent.id()), adminToken());

    assertThat(response.statusCode()).as("patch the parent").isEqualTo(200);
    Category read = categories.getCategoryTree(category.id()).as(Category.class);
    assertAll(
        () -> assertThat(read.parentId()).as("parent after the patch").isEqualTo(parent.id()),
        () -> assertThat(read.name())
            .as("name after the patch (unchanged)")
            .isEqualTo(category.name()),
        () -> assertThat(read.slug())
            .as("slug after the patch (unchanged)")
            .isEqualTo(category.slug()),
        () -> assertThat(categories.getCategoryTree(parent.id()).as(Category.class).subCategories())
            .as("children of the new parent")
            .extracting(Category::id)
            .containsExactly(category.id()));
  }

  /**
   * Invalid values are rejected with 422 and the category keeps its data.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param changes    the invalid partial update
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidPatches")
  @DisplayName("PATCH /categories/{id} returns 422 for invalid data")
  @Description("""
      1. Create a category through the API.
      2. Send PATCH /categories/{id} with the admin token and one invalid value (the case under
         test).
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      5. Read the category and verify its name and slug did not change.
      """)
  void patchWithInvalidDataReturns422Test(
      String caseName, CategoryPatchRequest changes, String errorField) {
    Category category = createCategory(CategoryRequestFactory.valid());

    Response response = categories.patch(category.id(), changes, adminToken());

    assertThat(response.statusCode()).as("patch the category with invalid data (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField))
            .as("error messages of '%s'", errorField).isNotEmpty());
    Category read = categories.getCategoryTree(category.id()).as(Category.class);
    assertAll(
        () -> assertThat(read.name())
            .as("name after the rejected patch")
            .isEqualTo(category.name()),
        () -> assertThat(read.slug())
            .as("slug after the rejected patch")
            .isEqualTo(category.slug()));
  }

  static Stream<Arguments> invalidPatches() {
    return Stream.of(
        Arguments.of("name has 121 characters",
            CategoryPatchRequest.ofName(ofLength(MAX_NAME_LENGTH + 1)), "name"),
        Arguments.of("name has a subscript character",
            CategoryPatchRequest.ofName("H₂O"), "name"),
        Arguments.of("slug has a space", CategoryPatchRequest.ofSlug("two words"), "slug"),
        Arguments.of("slug has a non-ASCII letter",
            CategoryPatchRequest.ofSlug(uniqueWord() + "é"), "slug"));
  }

  /**
   * A slug of another category cannot be taken over: 409 with a message on the slug.
   */
  @Test
  @DisplayName("PATCH /categories/{id} returns 409 for a slug that another category has")
  @Description("""
      1. Create two categories through the API.
      2. Send PATCH /categories/{id} for the second one with the admin token and the slug of the
         first one.
      3. Verify the response status is 409 and the error body has exactly one key: 'slug'.
      4. Read the second category and verify it still has its own slug.
      """)
  void patchWithTakenSlugReturns409Test() {
    Category first = createCategory(CategoryRequestFactory.valid());
    Category second = createCategory(CategoryRequestFactory.valid());

    Response response = categories.patch(second.id(), CategoryPatchRequest.ofSlug(first.slug()),
        adminToken());

    assertThat(response.statusCode()).as("patch the category with a taken slug")
        .isEqualTo(409);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys("slug"),
        () -> assertThat(categories.getCategoryTree(second.id()).as(Category.class).slug())
            .as("slug after the rejected patch")
            .isEqualTo(second.slug()));
  }

  /**
   * Sending the slug a category already has changes nothing and should succeed; the stand treats
   * it as a duplicate.
   */
  @Test
  @Disabled("BUG: PATCH with the category's own slug returns 409 instead of 200")
  @DisplayName("PATCH /categories/{id} returns 200 for the slug the category already has")
  @Description("""
      1. Create a category through the API.
      2. Send PATCH /categories/{id} with the admin token and the slug the category already has.
      3. Verify the response status is 200.
      """)
  void patchWithOwnSlugReturns200Test() {
    Category category = createCategory(CategoryRequestFactory.valid());

    Response response = categories.patch(category.id(), CategoryPatchRequest.ofSlug(category.slug()),
        adminToken());

    assertThat(response.statusCode()).as("patch the category with its own slug")
        .isEqualTo(200);
  }

  /**
   * A category must not become its own parent. The stand accepts it with 200 and then answers 500
   * for {@code GET /categories/tree/{id}}; when this bug is fixed the request is refused and the
   * test leaves nothing behind (if the bug is still there, the category cannot be deleted).
   */
  @Test
  @Disabled("BUG: PATCH with parent_id equal to the category's own id returns 200 and corrupts "
      + "the tree (GET /categories/tree/{id} then returns 500)")
  @DisplayName("PATCH /categories/{id} returns a client error when the parent is the category itself")
  @Description("""
      1. Create a category through the API.
      2. Send PATCH /categories/{id} with the admin token and the id of the category itself as
         parent_id.
      3. Verify the response status is a client error (4xx).
      4. Read the category with GET /categories/tree/{id} and verify the status is 200.
      """)
  void patchWithOwnIdAsParentReturns4xxTest() {
    Category category = createCategory(CategoryRequestFactory.valid());

    Response response = categories.patch(category.id(),
        CategoryPatchRequest.ofParentId(category.id()), adminToken());

    assertAll(
        () -> assertThat(response.statusCode()).as("patch the category with itself as the parent")
            .isBetween(400, 499),
        () -> assertThat(categories.getCategoryTree(category.id()).statusCode())
            .as("get the category tree after the patch").isEqualTo(200));
  }

  /**
   * Patching a category that does not exist is answered with 404.
   */
  @Test
  @DisplayName("PATCH /categories/{id} returns 404 for an unknown id")
  @Description("""
      1. Send PATCH /categories/<id that does not exist> with a new name and the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void patchUnknownCategoryReturns404Test() {
    Response response = categories.patch("no-such-category",
        CategoryPatchRequest.ofName("Any name"), adminToken());

    assertThat(response.statusCode()).as("patch an unknown category").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  /**
   * Patching a category needs an admin; the stand does not check it and answers 200.
   */
  @Test
  @Disabled(UNAUTHORIZED_BUG)
  @DisplayName("PATCH /categories/{id} returns 401 without a token")
  @Description("""
      1. Create a category through the API.
      2. Send PATCH /categories/{id} with a new name and without a token.
      3. Verify the response status is 401.
      4. Verify the category still has its old name.
      """)
  void patchCategoryWithoutTokenReturns401Test() {
    Category category = createCategory(CategoryRequestFactory.valid());

    Response response = categories.patch(category.id(),
        CategoryPatchRequest.ofName(uniqueWord()), null);

    assertAll(
        () -> assertThat(response.statusCode()).as("patch the category without a token")
            .isEqualTo(401),
        () -> assertThat(categories.getCategoryTree(category.id()).as(Category.class).name())
            .as("name after the rejected patch")
            .isEqualTo(category.name()));
  }

  // ---------------------------------------------------------------- DELETE /categories/{id}

  /**
   * An admin deletes a category: it is gone for readers and for a second delete.
   */
  @Test
  @DisplayName("DELETE /categories/{id} returns 204 and removes the category")
  @Description("""
      1. Create a category through the API.
      2. Send DELETE /categories/{id} with the admin token.
      3. Verify the response status is 204 and the body is empty.
      4. Verify GET /categories/tree/{id} now returns 404.
      5. Send the same DELETE again and verify it returns 404 too.
      """)
  void deleteCategoryRemovesCategoryTest() {
    Category created = createCategory(CategoryRequestFactory.valid());
    String adminToken = adminToken();

    Response response = categories.delete(created.id(), adminToken);

    assertThat(response.statusCode()).as("delete the category").isEqualTo(204);
    assertAll(
        () -> assertThat(response.asString()).as("response body").isEmpty(),
        () -> assertThat(categories.getCategoryTree(created.id()).statusCode())
            .as("get the deleted category").isEqualTo(404));
    assertThat(categories.delete(created.id(), adminToken).statusCode())
        .as("delete the category again").isEqualTo(404);
  }

  /**
   * A parent can be deleted once its child is gone.
   */
  @Test
  @DisplayName("DELETE /categories/{id} deletes a child first and then its parent")
  @Description("""
      1. Create a root category and a child of it through the API.
      2. Delete the child with the admin token and verify the status is 204.
      3. Read the root with GET /categories/tree/{id} and verify it has no sub categories.
      4. Delete the root and verify the status is 204.
      """)
  void deleteChildThenParentTest() {
    Category root = createCategory(CategoryRequestFactory.valid());
    Category child = createCategory(CategoryRequestFactory.valid().withParentId(root.id()));
    String adminToken = adminToken();

    assertThat(categories.delete(child.id(), adminToken).statusCode())
        .as("delete the child").isEqualTo(204);
    assertThat(categories.getCategoryTree(root.id()).as(Category.class).subCategories())
        .as("children of the root after the child is deleted").isEmpty();
    assertThat(categories.delete(root.id(), adminToken).statusCode())
        .as("delete the root").isEqualTo(204);
  }

  /**
   * A category that has a subcategory cannot be deleted: 409, and both stay.
   */
  @Test
  @DisplayName("DELETE /categories/{id} returns 409 for a category that has a subcategory")
  @Description("""
      1. Create a root category and a child of it through the API.
      2. Send DELETE /categories/{id} for the root with the admin token.
      3. Verify the response status is 409 and the message says the category is used elsewhere.
      4. Verify the root and the child still exist: GET /categories/tree/{id} returns 200 for
         both.
      """)
  void deleteCategoryWithSubcategoryReturns409Test() {
    Category root = createCategory(CategoryRequestFactory.valid());
    Category child = createCategory(CategoryRequestFactory.valid().withParentId(root.id()));

    Response response = categories.delete(root.id(), adminToken());

    assertThat(response.statusCode()).as("delete a category that has a subcategory")
        .isEqualTo(409);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).as("error message")
            .contains("used elsewhere"),
        () -> assertThat(categories.getCategoryTree(root.id()).statusCode())
            .as("get the root after the rejected delete").isEqualTo(200),
        () -> assertThat(categories.getCategoryTree(child.id()).statusCode())
            .as("get the child after the rejected delete").isEqualTo(200));
  }

  /**
   * A category that a product uses cannot be deleted: 409, and the category stays.
   */
  @Test
  @DisplayName("DELETE /categories/{id} returns 409 for a category that a product uses")
  @Description("""
      1. Create a category through the API.
      2. Create a product that belongs to this category.
      3. Send DELETE /categories/{id} with the admin token.
      4. Verify the response status is 409 and the message says the category is used elsewhere.
      5. Verify the category still exists: GET /categories/tree/{id} returns 200.
      6. Delete the product (so that the category can be cleaned up).
      """)
  void deleteCategoryUsedByProductReturns409Test() {
    Category created = createCategory(CategoryRequestFactory.valid());
    ProductsClient products = new ProductsClient(SPEC);
    String adminToken = adminToken();
    ProductRequest productRequest = ProductRequestFactory.valid(catalogueProduct(products))
        .withCategoryId(created.id());
    Response productResponse = products.create(productRequest, adminToken);
    assertThat(productResponse.statusCode()).as("precondition: create a product").isEqualTo(201);
    String productId = productResponse.as(ProductResponse.class).id();

    try {
      Response response = categories.delete(created.id(), adminToken);

      assertThat(response.statusCode()).as("delete a category used by a product")
          .isEqualTo(409);
      assertThat(response.jsonPath().getString("message")).as("error message")
          .contains("used elsewhere");
      assertThat(categories.getCategoryTree(created.id()).statusCode())
          .as("get the category after the rejected delete").isEqualTo(200);
    } finally {
      products.delete(productId, adminToken);
    }
  }

  /**
   * A request without a valid token is not authenticated: 401, and the category stays.
   *
   * @param caseName what is wrong with the token, shown in the test name
   * @param token    the token to send, {@code null} for none
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("unauthenticatedTokens")
  @DisplayName("DELETE /categories/{id} returns 401 without a valid token")
  @Description("""
      1. Create a category through the API.
      2. Send DELETE /categories/{id} without a token or with an invalid one (the case under
         test).
      3. Verify the response status is 401 and the message is "Unauthorized".
      4. Verify the category still exists: GET /categories/tree/{id} returns 200.
      """)
  void deleteWithoutValidTokenReturns401Test(String caseName, String token) {
    Category created = createCategory(CategoryRequestFactory.valid());

    Response response = categories.delete(created.id(), token);

    assertThat(response.statusCode()).as("delete the category (%s)", caseName).isEqualTo(401);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).as("error message")
            .isEqualTo("Unauthorized"),
        () -> assertThat(categories.getCategoryTree(created.id()).statusCode())
            .as("get the category after the rejected delete").isEqualTo(200));
  }

  static Stream<Arguments> unauthenticatedTokens() {
    return Stream.of(
        Arguments.of("no token", null),
        Arguments.of("invalid token", "not-a-jwt"));
  }

  /**
   * A logged-in customer is not allowed to delete categories: 403, and the category stays.
   */
  @Test
  @DisplayName("DELETE /categories/{id} returns 403 for a customer")
  @Description("""
      1. Create a category through the API.
      2. Send DELETE /categories/{id} with the customer token.
      3. Verify the response status is 403 and the message is "Forbidden".
      4. Verify the category still exists: GET /categories/tree/{id} returns 200.
      """)
  void deleteAsCustomerReturns403Test() {
    Category created = createCategory(CategoryRequestFactory.valid());

    Response response = categories.delete(created.id(), customerToken());

    assertThat(response.statusCode()).as("delete the category as a customer").isEqualTo(403);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).as("error message")
            .isEqualTo("Forbidden"),
        () -> assertThat(categories.getCategoryTree(created.id()).statusCode())
            .as("get the category after the rejected delete").isEqualTo(200));
  }

  /**
   * Deleting a category that does not exist is answered with 404.
   */
  @Test
  @DisplayName("DELETE /categories/{id} returns 404 for an unknown id")
  @Description("""
      1. Send DELETE /categories/<id that does not exist> with the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void deleteUnknownCategoryReturns404Test() {
    Response response = categories.delete("no-such-category", adminToken());

    assertThat(response.statusCode()).as("delete an unknown category").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  // ---------------------------------------------------------------- helpers

  /** Schedules cleanup if the request unexpectedly created a category. */
  private void registerIfCreated(Response response) {
    if (response.statusCode() == 201) {
      deleteAfterTest(response.jsonPath().getString("id"));
    }
  }

  /** A seeded product whose brand and image the test product reuses. */
  private static ProductResponse catalogueProduct(ProductsClient products) {
    ProductPage page = products.getProducts(1).as(ProductPage.class);
    assertThat(page.data()).as("seeded catalogue is not empty").isNotEmpty();
    return page.data().get(0);
  }

  private static Arguments invalid(
      String caseName, UnaryOperator<CategoryRequest> change, String errorField) {
    return Arguments.of(caseName, change, errorField);
  }
}
