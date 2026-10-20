package api;

import api.model.requests.CategoryRequest;
import api.model.responses.Category;
import helpers.CategoryRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests of the read endpoints of {@code /categories}: the flat list, the tree (all roots, one
 * category, filtered by slug), and search, the tree and the search also through the HTTP
 * {@code QUERY} method that takes the parameters in a JSON body. All of them are public (no token).
 *
 * <p>The seeded categories are only read. The API caches every search text for an hour and never
 * drops the entry, so a search test uses a unique word, creates the category first and searches
 * only once for that word. {@link BaseCategoriesTest} deletes the categories a test created.
 */
public class CategoriesReadTest extends BaseCategoriesTest {

  private static final String JSON = "application/json";
  private static final String NOT_FOUND = "Requested item not found";
  private static final String SEEDED_ROOT = "Hand Tools";
  private static final String SEEDED_ROOT_SLUG = "hand-tools";
  private static final String SEEDED_CHILD = "Pliers";
  private static final List<String> SEEDED_ROOTS = List.of(SEEDED_ROOT, "Power Tools", "Other");

  // ---------------------------------------------------------------- GET /categories

  /**
   * The flat list holds every category, roots and children side by side, without nesting.
   */
  @Test
  @DisplayName("GET /categories returns 200 and all categories as a flat list")
  @Description("""
      1. Request GET /categories.
      2. Verify the response status is 200.
      3. Verify every category has an id, a name and a slug, and none has nested sub_categories.
      4. Verify the seeded roots Hand Tools, Power Tools and Other are there with no parent.
      5. Verify the parent of every child is a category of the same list.
      """)
  void getCategoriesReturnsFlatList() {
    Response response = categories.getCategories();

    assertThat(response.statusCode()).isEqualTo(200);
    List<Category> all = List.of(response.as(Category[].class));
    assertThat(all).allSatisfy(category -> {
      assertThat(category.id()).isNotBlank();
      assertThat(category.name()).isNotBlank();
      assertThat(category.slug()).isNotBlank();
      assertThat(category.subCategories()).isNull();
    });
    assertThat(all).filteredOn(category -> SEEDED_ROOTS.contains(category.name()))
        .hasSize(SEEDED_ROOTS.size())
        .allSatisfy(root -> assertThat(root.parentId()).isNull());
    List<String> ids = all.stream().map(Category::id).toList();
    assertThat(all).filteredOn(category -> category.parentId() != null)
        .isNotEmpty()
        .allSatisfy(child -> assertThat(ids).contains(child.parentId()));
  }

  /**
   * A category created by the test shows up in the list at once, with its parent.
   */
  @Test
  @DisplayName("GET /categories lists newly created categories with their parent")
  @Description("""
      1. Create a root category and a child of it through the API.
      2. Request GET /categories.
      3. Verify the response status is 200.
      4. Verify the root is in the list without a parent and the child is in the list with the
         root as its parent.
      """)
  void getCategoriesListsCreatedCategories() {
    Category root = createCategory(CategoryRequestFactory.valid());
    Category child = createCategory(CategoryRequestFactory.valid().withParentId(root.id()));

    Response response = categories.getCategories();

    assertThat(response.statusCode()).isEqualTo(200);
    List<Category> all = List.of(response.as(Category[].class));
    assertThat(all).filteredOn(category -> category.id().equals(root.id()))
        .singleElement().satisfies(found -> assertThat(found.parentId()).isNull());
    assertThat(all).filteredOn(category -> category.id().equals(child.id()))
        .singleElement().satisfies(found -> assertThat(found.parentId()).isEqualTo(root.id()));
  }

  // ---------------------------------------------------------------- GET /categories/tree

  /**
   * The tree lists the roots only, each with its children nested.
   */
  @Test
  @DisplayName("GET /categories/tree returns 200 and the root categories with their children")
  @Description("""
      1. Request GET /categories/tree.
      2. Verify the response status is 200.
      3. Verify every category at the top level is a root (no parent) and has a sub_categories
         list.
      4. Verify the seeded roots Hand Tools, Power Tools and Other are there.
      5. Verify Hand Tools holds the child Pliers, whose parent is Hand Tools and which has no
         children of its own.
      """)
  void getTreeReturnsRootsWithChildren() {
    Response response = categories.getTree(Map.of());

    assertThat(response.statusCode()).isEqualTo(200);
    List<Category> roots = List.of(response.as(Category[].class));
    assertThat(roots).allSatisfy(root -> {
      assertThat(root.parentId()).isNull();
      assertThat(root.subCategories()).isNotNull();
    });
    assertThat(roots).extracting(Category::name).contains(SEEDED_ROOTS.toArray(String[]::new));
    Category handTools = byName(roots, SEEDED_ROOT);
    assertThat(handTools.subCategories()).filteredOn(child -> child.name().equals(SEEDED_CHILD))
        .singleElement().satisfies(pliers -> {
          assertThat(pliers.parentId()).isEqualTo(handTools.id());
          assertThat(pliers.subCategories()).isEmpty();
        });
  }

  /**
   * A child shows up inside its parent, not at the top level.
   */
  @Test
  @DisplayName("GET /categories/tree nests a created child under its parent")
  @Description("""
      1. Create a root category and a child of it through the API.
      2. Request GET /categories/tree.
      3. Verify the response status is 200.
      4. Verify the root is at the top level and the child is not.
      5. Verify the child is in the sub_categories of the root.
      """)
  void getTreeNestsCreatedChild() {
    Category root = createCategory(CategoryRequestFactory.valid());
    Category child = createCategory(CategoryRequestFactory.valid().withParentId(root.id()));

    Response response = categories.getTree(Map.of());

    assertThat(response.statusCode()).isEqualTo(200);
    List<Category> roots = List.of(response.as(Category[].class));
    assertThat(roots).extracting(Category::id).contains(root.id()).doesNotContain(child.id());
    assertThat(roots).filteredOn(found -> found.id().equals(root.id()))
        .singleElement()
        .satisfies(found -> assertThat(found.subCategories())
            .extracting(Category::id).containsExactly(child.id()));
  }

  /**
   * The slug filter narrows the tree to one root.
   */
  @Test
  @DisplayName("GET /categories/tree?by_category_slug returns only that root")
  @Description("""
      1. Request GET /categories/tree?by_category_slug=hand-tools.
      2. Verify the response status is 200.
      3. Verify exactly one category is returned: Hand Tools, with its children.
      """)
  void getTreeFilteredBySlug() {
    Response response = categories.getTree(Map.of("by_category_slug", SEEDED_ROOT_SLUG));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class))).singleElement().satisfies(root -> {
      assertThat(root.name()).isEqualTo(SEEDED_ROOT);
      assertThat(root.subCategories()).isNotEmpty();
    });
  }

  /**
   * The filter works on roots: the slug of a child or of nothing gives an empty array.
   *
   * @param caseName what is special about the slug, shown in the test name
   * @param slug     value of the {@code by_category_slug} parameter
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("slugsWithoutRoot")
  @DisplayName("GET /categories/tree?by_category_slug returns an empty array for a slug without a root")
  @Description("""
      1. Request GET /categories/tree with by_category_slug (the case under test).
      2. Verify the response status is 200.
      3. Verify the array is empty.
      """)
  void getTreeFilteredByUnknownRootIsEmpty(String caseName, String slug) {
    Response response = categories.getTree(Map.of("by_category_slug", slug));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(Category[].class)).isEmpty();
  }

  static Stream<Arguments> slugsWithoutRoot() {
    return Stream.of(
        Arguments.of("slug of a subcategory", "pliers"),
        Arguments.of("slug that does not exist", "no-such-slug"));
  }

  // ---------------------------------------------------------------- QUERY /categories/tree

  /**
   * {@code QUERY} with an empty body returns the same tree as {@code GET}.
   */
  @Test
  @DisplayName("QUERY /categories/tree returns the same tree as GET /categories/tree")
  @Description("""
      1. Request GET /categories/tree.
      2. Request QUERY /categories/tree with the JSON body {}.
      3. Verify the QUERY response status is 200.
      4. Verify it holds the same roots, in the same order, as the GET response.
      5. Verify the QUERY response header Accept-Query is application/json.
      """)
  void queryTreeMatchesGet() {
    List<Category> expected = List.of(categories.getTree(Map.of()).as(Category[].class));

    Response response = categories.queryTree(Map.of());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class))).extracting(Category::id)
        .containsExactlyElementsOf(expected.stream().map(Category::id).toList());
    assertThat(response.header("Accept-Query")).isEqualTo(JSON);
  }

  /**
   * The slug filter travels in the {@code QUERY} body just as it does in the query string.
   */
  @Test
  @DisplayName("QUERY /categories/tree applies a filter from the body")
  @Description("""
      1. Request QUERY /categories/tree with the JSON body {"by_category_slug": "hand-tools"}.
      2. Verify the response status is 200.
      3. Verify exactly one category is returned: Hand Tools.
      """)
  void queryTreeAppliesFilter() {
    Response response = categories.queryTree(Map.of("by_category_slug", SEEDED_ROOT_SLUG));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class))).extracting(Category::name)
        .containsExactly(SEEDED_ROOT);
  }

  /**
   * {@code QUERY} bodies must be JSON; the API refuses any other content type.
   */
  @Test
  @DisplayName("QUERY /categories/tree returns 415 for a body that is not JSON")
  @Description("""
      1. Request QUERY /categories/tree with Content-Type text/plain.
      2. Verify the response status is 415.
      3. Verify the error message says the content type must be application/json.
      """)
  void queryTreeRejectsNonJsonBody() {
    Response response = categories.queryTree("by_category_slug=hand-tools", "text/plain");

    assertThat(response.statusCode()).isEqualTo(415);
    assertThat(response.jsonPath().getString("message")).contains(JSON);
  }

  // ---------------------------------------------------------------- GET /categories/tree/{id}

  /**
   * One category comes back with its children, and a child knows its parent.
   */
  @Test
  @DisplayName("GET /categories/tree/{id} returns 200 and the category with its children")
  @Description("""
      1. Create a root category and a child of it through the API.
      2. Request GET /categories/tree/{id} for the root.
      3. Verify the response status is 200, the name and slug equal the created ones, there is
         no parent, and the only sub category is the child.
      4. Request GET /categories/tree/{id} for the child.
      5. Verify its parent is the root and it has no sub categories.
      """)
  void getCategoryTreeReturnsCategoryWithChildren() {
    CategoryRequest rootRequest = CategoryRequestFactory.valid();
    Category root = createCategory(rootRequest);
    Category child = createCategory(CategoryRequestFactory.valid().withParentId(root.id()));

    Response rootResponse = categories.getCategoryTree(root.id());

    assertThat(rootResponse.statusCode()).isEqualTo(200);
    Category foundRoot = rootResponse.as(Category.class);
    assertThat(foundRoot.name()).isEqualTo(rootRequest.name());
    assertThat(foundRoot.slug()).isEqualTo(rootRequest.slug());
    assertThat(foundRoot.parentId()).isNull();
    assertThat(foundRoot.subCategories()).extracting(Category::id).containsExactly(child.id());

    Category foundChild = categories.getCategoryTree(child.id()).as(Category.class);
    assertThat(foundChild.parentId()).isEqualTo(root.id());
    assertThat(foundChild.subCategories()).isEmpty();
  }

  /**
   * An id that no category has is answered with 404 and a message.
   */
  @Test
  @DisplayName("GET /categories/tree/{id} returns 404 for an unknown id")
  @Description("""
      1. Request GET /categories/tree/<id that does not exist>.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void getUnknownCategoryTreeReturns404() {
    Response response = categories.getCategoryTree("no-such-category");

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND);
  }

  // ---------------------------------------------------------------- GET /categories/search

  /**
   * Search finds a category by a word of its name.
   */
  @Test
  @DisplayName("GET /categories/search returns 200 and the matching category")
  @Description("""
      1. Create a category whose name contains a unique word.
      2. Request GET /categories/search?q=<unique word>.
      3. Verify the response status is 200.
      4. Verify exactly one category is found and it is the created one, with the same name and
         slug.
      """)
  void searchFindsCategoryByName() {
    Category created = createCategory(CategoryRequestFactory.valid());

    Response response = categories.search(Map.of("q", firstWord(created.name())));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class))).singleElement().satisfies(found -> {
      assertThat(found.id()).isEqualTo(created.id());
      assertThat(found.name()).isEqualTo(created.name());
      assertThat(found.slug()).isEqualTo(created.slug());
    });
  }

  /**
   * Upper case in the query does not change the result.
   */
  @Test
  @DisplayName("GET /categories/search ignores the case of the query")
  @Description("""
      1. Create a category whose name contains a unique word.
      2. Search for the word in upper case.
      3. Verify the response status is 200.
      4. Verify the created category is found.
      """)
  void searchIgnoresCase() {
    Category created = createCategory(CategoryRequestFactory.valid());

    Response response = categories.search(Map.of("q", firstWord(created.name()).toUpperCase()));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class))).extracting(Category::id)
        .containsExactly(created.id());
  }

  /**
   * A query shorter than 4 characters is matched as a substring of the name.
   */
  @Test
  @DisplayName("GET /categories/search matches a short query as part of the name")
  @Description("""
      1. Request GET /categories/search?q=ham (3 characters).
      2. Verify the response status is 200 and the array is not empty.
      3. Verify every found name contains "ham", ignoring case.
      """)
  void searchWithShortQueryMatchesSubstring() {
    Response response = categories.search(Map.of("q", "ham"));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class)))
        .isNotEmpty()
        .allSatisfy(category -> assertThat(category.name().toLowerCase()).contains("ham"));
  }

  /**
   * A found parent carries its children.
   */
  @Test
  @DisplayName("GET /categories/search returns a found parent with its children nested")
  @Description("""
      1. Create a root category whose name contains a unique word, and a child of it with
         another name.
      2. Request GET /categories/search?q=<unique word of the root>.
      3. Verify the response status is 200 and only the root is found.
      4. Verify the child is in the sub_categories of the found root.
      """)
  void searchReturnsParentWithChildren() {
    Category root = createCategory(CategoryRequestFactory.valid());
    Category child = createCategory(CategoryRequestFactory.valid().withParentId(root.id()));

    Response response = categories.search(Map.of("q", firstWord(root.name())));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class))).singleElement().satisfies(found -> {
      assertThat(found.id()).isEqualTo(root.id());
      assertThat(found.subCategories()).extracting(Category::id).containsExactly(child.id());
    });
  }

  /**
   * A text that no category contains gives an empty array, not an error.
   */
  @Test
  @DisplayName("GET /categories/search returns an empty array when nothing matches")
  @Description("""
      1. Request GET /categories/search?q=zzzzzzzz.
      2. Verify the response status is 200.
      3. Verify the array is empty.
      """)
  void searchWithoutMatchReturnsEmptyArray() {
    Response response = categories.search(Map.of("q", "zzzzzzzz"));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(Category[].class)).isEmpty();
  }

  /**
   * Characters that are special for the search must not crash it; the stand answers 500.
   *
   * @param query the search text
   */
  @ParameterizedTest(name = "q={0}")
  @ValueSource(strings = {"hand*", "(hand", "@@@@"})
  @Disabled("BUG: GET /categories/search?q=<text with * ( @> returns 500 instead of 200")
  @DisplayName("GET /categories/search returns 200 for a query with special characters")
  @Description("""
      1. Request GET /categories/search with a query that contains a special character.
      2. Verify the response status is 200 (an empty array is fine, an error is not).
      """)
  void searchWithSpecialCharactersDoesNotFail(String query) {
    Response response = categories.search(Map.of("q", query));

    assertThat(response.statusCode()).isEqualTo(200);
  }

  /**
   * A deleted category must not be found any more; the stand serves the cached search result for
   * an hour.
   */
  @Test
  @Disabled("BUG: the search result is cached and not refreshed after a category is deleted")
  @DisplayName("GET /categories/search does not return a deleted category")
  @Description("""
      1. Create a category whose name contains a unique word and search for the word: it is
         found.
      2. Delete the category with the admin token.
      3. Search for the same word again.
      4. Verify the response status is 200 and the array is empty.
      """)
  void searchDoesNotReturnDeletedCategory() {
    Category created = createCategory(CategoryRequestFactory.valid());
    String word = firstWord(created.name());
    assertThat(List.of(categories.search(Map.of("q", word)).as(Category[].class)))
        .extracting(Category::id).containsExactly(created.id());
    assertThat(categories.delete(created.id(), adminToken()).statusCode()).isEqualTo(204);

    Response response = categories.search(Map.of("q", word));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(Category[].class)).isEmpty();
  }

  // ---------------------------------------------------------------- QUERY /categories/search

  /**
   * {@code QUERY} search with the text in the body finds what {@code GET} search finds.
   */
  @Test
  @DisplayName("QUERY /categories/search returns the same result as GET /categories/search")
  @Description("""
      1. Create a category whose name contains a unique word.
      2. Request QUERY /categories/search with the JSON body {"q": "<unique word>"}.
      3. Verify the response status is 200.
      4. Verify exactly the created category is found.
      """)
  void querySearchMatchesGet() {
    Category created = createCategory(CategoryRequestFactory.valid());

    Response response = categories.querySearch(Map.of("q", firstWord(created.name())));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class))).extracting(Category::id)
        .containsExactly(created.id());
  }

  /**
   * Without a query text the search lists every category.
   */
  @Test
  @DisplayName("QUERY /categories/search with an empty JSON body returns all categories")
  @Description("""
      1. Request QUERY /categories/search with the JSON body {}.
      2. Verify the response status is 200.
      3. Verify the seeded roots and the subcategory Pliers are in the result.
      """)
  void querySearchWithEmptyBodyReturnsAllCategories() {
    Response response = categories.querySearch(Map.of());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Category[].class))).extracting(Category::name)
        .contains(SEEDED_ROOTS.toArray(String[]::new))
        .contains(SEEDED_CHILD);
  }

  /**
   * {@code QUERY} search bodies must be JSON too.
   */
  @Test
  @DisplayName("QUERY /categories/search returns 415 for a body that is not JSON")
  @Description("""
      1. Request QUERY /categories/search with Content-Type text/plain.
      2. Verify the response status is 415.
      3. Verify the error message says the content type must be application/json.
      """)
  void querySearchRejectsNonJsonBody() {
    Response response = categories.querySearch("q=hammer", "text/plain");

    assertThat(response.statusCode()).isEqualTo(415);
    assertThat(response.jsonPath().getString("message")).contains(JSON);
  }

  // ---------------------------------------------------------------- helpers

  private static Category byName(List<Category> list, String name) {
    return list.stream().filter(category -> category.name().equals(name)).findFirst()
        .orElseThrow(() -> new AssertionError("Category not found: " + name));
  }

  /** The unique word the factory puts first in a category name. */
  private static String firstWord(String name) {
    return name.split(" ")[0];
  }
}
