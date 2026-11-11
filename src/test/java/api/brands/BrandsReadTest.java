package api.brands;

import api.model.requests.BrandRequest;
import api.model.responses.Brand;
import helpers.BrandRequestFactory;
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
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the read endpoints of {@code /brands}: the list of all brands, one brand, and the
 * search, also through the HTTP {@code QUERY} method that takes the text in a JSON body. All of
 * them are public (no token).
 *
 * <p>The seeded brands are only read. The API caches every search text for an hour and never
 * drops the entry, so a search test uses a unique word, creates the brand first and searches only
 * after that. {@link BaseBrandsTest} deletes the created brands afterwards.
 */
public class BrandsReadTest extends BaseBrandsTest {

  private static final String JSON = "application/json";
  private static final String SEEDED_BRAND = "ForgeFlex Tools";
  private static final String OTHER_SEEDED_BRAND = "MightyCraft Hardware";

  // ---------------------------------------------------------------- GET /brands

  /**
   * The list is a plain array of brands with all their fields, seeded brands included.
   */
  @Test
  @DisplayName("GET /brands returns 200 and all brands")
  @Description("""
      1. Request GET /brands.
      2. Verify the response status is 200 and the body is a JSON array.
      3. Verify every brand has a non-blank id, name and slug.
      4. Verify the seeded brands "ForgeFlex Tools" and "MightyCraft Hardware" are in the list.
      """)
  void getBrandsReturnsAllBrandsTest() {
    Response response = brands.getBrands();

    assertThat(response.statusCode()).as("get all brands").isEqualTo(200);
    List<Brand> all = List.of(response.as(Brand[].class));
    assertAll(
        () -> assertThat(all).as("all brands").allSatisfy(brand -> {
          assertThat(brand.id()).as("brand id").isNotBlank();
          assertThat(brand.name()).as("brand name").isNotBlank();
          assertThat(brand.slug()).as("brand slug").isNotBlank();
        }),
        () -> assertThat(all).as("names of all brands").extracting(Brand::name)
            .contains(SEEDED_BRAND, OTHER_SEEDED_BRAND));
  }

  /**
   * A new brand is listed straight away.
   */
  @Test
  @DisplayName("GET /brands lists a newly created brand")
  @Description("""
      1. Create a brand with a unique name and slug through the API.
      2. Request GET /brands.
      3. Verify the response status is 200.
      4. Verify the list contains the created brand with the same id, name and slug.
      """)
  void getBrandsListsCreatedBrandTest() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.getBrands();

    assertThat(response.statusCode()).as("get all brands").isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).as("all brands").contains(created);
  }

  // ---------------------------------------------------------------- GET /brands/{id}

  /**
   * One brand comes back with everything that was stored.
   */
  @Test
  @DisplayName("GET /brands/{id} returns 200 and the brand")
  @Description("""
      1. Create a brand with a unique name and slug through the API.
      2. Request it: GET /brands/{id}.
      3. Verify the response status is 200.
      4. Verify id, name and slug equal the created brand.
      """)
  void getBrandReturnsBrandTest() {
    BrandRequest request = BrandRequestFactory.valid();
    Brand created = createBrand(request);

    Response response = brands.getBrand(created.id());

    assertThat(response.statusCode()).as("get the brand").isEqualTo(200);
    Brand brand = response.as(Brand.class);
    assertAll(
        () -> assertThat(brand.id()).as("brand id").isEqualTo(created.id()),
        () -> assertThat(brand.name()).as("brand name").isEqualTo(request.name()),
        () -> assertThat(brand.slug()).as("brand slug").isEqualTo(request.slug()));
  }

  /**
   * An id that no brand has is answered with 404 and a message.
   */
  @Test
  @DisplayName("GET /brands/{id} returns 404 for an unknown id")
  @Description("""
      1. Request GET /brands/<id that does not exist>.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void getUnknownBrandReturns404Test() {
    Response response = brands.getBrand("no-such-brand");

    assertThat(response.statusCode()).as("get an unknown brand").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo("Requested item not found");
  }

  // ---------------------------------------------------------------- GET /brands/search

  /**
   * Search finds a brand by a word of its name.
   */
  @Test
  @DisplayName("GET /brands/search returns 200 and the matching brand")
  @Description("""
      1. Create a brand whose name contains a unique word.
      2. Request GET /brands/search?q=<unique word>.
      3. Verify the response status is 200.
      4. Verify exactly one brand is found and it equals the created one.
      """)
  void searchFindsBrandByNameTest() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.search(Map.of("q", firstWord(created.name())));

    assertThat(response.statusCode()).as("search a brand by name").isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).as("brands found").containsExactly(created);
  }

  /**
   * Upper case in the query does not change the result.
   */
  @Test
  @DisplayName("GET /brands/search ignores the case of the query")
  @Description("""
      1. Create a brand whose name contains a unique word.
      2. Search for the word in upper case.
      3. Verify the response status is 200.
      4. Verify exactly the created brand is found.
      """)
  void searchIgnoresCaseTest() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.search(Map.of("q", firstWord(created.name()).toUpperCase()));

    assertThat(response.statusCode()).as("search with an upper-case query").isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).as("brands found").containsExactly(created);
  }

  /**
   * A query shorter than 4 characters is matched as a substring of the name.
   */
  @Test
  @DisplayName("GET /brands/search matches a short query as part of the name")
  @Description("""
      1. Request GET /brands/search?q=ool (3 characters).
      2. Verify the response status is 200.
      3. Verify every found name contains "ool", ignoring case.
      4. Verify the seeded brand "ForgeFlex Tools" is among them.
      """)
  void searchWithShortQueryMatchesSubstringTest() {
    Response response = brands.search(Map.of("q", "ool"));

    assertThat(response.statusCode()).as("search with a short query").isEqualTo(200);
    List<Brand> found = List.of(response.as(Brand[].class));
    assertThat(found).as("names of the found brands").extracting(Brand::name)
        .allSatisfy(name -> assertThat(name.toLowerCase()).as("brand name").contains("ool"))
        .contains(SEEDED_BRAND);
  }

  /**
   * A word that no brand has gives an empty array, not an error.
   */
  @Test
  @DisplayName("GET /brands/search returns an empty array when nothing matches")
  @Description("""
      1. Request GET /brands/search?q=zzzzzzzz.
      2. Verify the response status is 200.
      3. Verify the body is an empty array.
      """)
  void searchWithoutMatchReturnsEmptyArrayTest() {
    Response response = brands.search(Map.of("q", "zzzzzzzz"));

    assertThat(response.statusCode()).as("search with no match").isEqualTo(200);
    assertThat(response.as(Brand[].class)).as("brands found").isEmpty();
  }

  /**
   * Without a query text the search lists every brand.
   *
   * @param caseName what is special about the query, shown in the test name
   * @param params   query parameters of the request
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("queriesWithoutText")
  @DisplayName("GET /brands/search returns all brands when the query text is missing or empty")
  @Description("""
      1. Request GET /brands/search without q, or with an empty q (the case under test).
      2. Verify the response status is 200.
      3. Verify the seeded brands "ForgeFlex Tools" and "MightyCraft Hardware" are in the result.
      """)
  void searchWithoutTextReturnsAllBrandsTest(String caseName, Map<String, String> params) {
    Response response = brands.search(params);

    assertThat(response.statusCode()).as("search without query text (%s)", caseName)
        .isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).as("names of the found brands")
        .extracting(Brand::name)
        .contains(SEEDED_BRAND, OTHER_SEEDED_BRAND);
  }

  static Stream<Arguments> queriesWithoutText() {
    return Stream.of(
        Arguments.of("q is missing", Map.of()),
        Arguments.of("q is empty", Map.of("q", "")));
  }

  /**
   * Characters that are special for the search must not crash it; the stand answers 500.
   *
   * @param query the search text
   */
  @ParameterizedTest(name = "q={0}")
  @ValueSource(strings = {"forge*", "(forge", "forge<", "@@@@"})
  @Disabled("BUG: GET /brands/search?q=<text with * ( < @> returns 500 instead of 200")
  @DisplayName("GET /brands/search returns 200 for a query with special characters")
  @Description("""
      1. Request GET /brands/search with a query that contains a special character.
      2. Verify the response status is 200 (an empty array is fine, an error is not).
      """)
  void searchWithSpecialCharactersDoesNotFailTest(String query) {
    Response response = brands.search(Map.of("q", query));

    assertThat(response.statusCode()).as("search with the query '%s'", query).isEqualTo(200);
  }

  /**
   * A deleted brand must not be found any more; the stand serves the cached search result for an
   * hour.
   */
  @Test
  @Disabled("BUG: the search result is cached and not refreshed after a brand is deleted")
  @DisplayName("GET /brands/search does not return a deleted brand")
  @Description("""
      1. Create a brand whose name contains a unique word and search for the word: it is found.
      2. Delete the brand with the admin token.
      3. Search for the same word again.
      4. Verify the response status is 200 and the array is empty.
      """)
  void searchDoesNotReturnDeletedBrandTest() {
    Brand created = createBrand(BrandRequestFactory.valid());
    String word = firstWord(created.name());
    assertThat(brands.search(Map.of("q", word)).as(Brand[].class))
        .as("brands found before the delete").containsExactly(created);
    assertThat(brands.delete(created.id(), adminToken()).statusCode())
        .as("delete the brand").isEqualTo(204);

    Response response = brands.search(Map.of("q", word));

    assertThat(response.statusCode()).as("search after the delete").isEqualTo(200);
    assertThat(response.as(Brand[].class)).as("brands found after the delete").isEmpty();
  }

  // ---------------------------------------------------------------- QUERY /brands/search

  /**
   * {@code QUERY} search with the text in the body finds what {@code GET} search finds.
   */
  @Test
  @DisplayName("QUERY /brands/search returns the same result as GET /brands/search")
  @Description("""
      1. Create a brand whose name contains a unique word.
      2. Request QUERY /brands/search with the JSON body {"q": "<unique word>"}.
      3. Verify the response status is 200.
      4. Verify exactly the created brand is found.
      5. Verify the response header Accept-Query is application/json.
      """)
  void querySearchMatchesGetTest() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.querySearch(Map.of("q", firstWord(created.name())));

    assertThat(response.statusCode()).as("QUERY search").isEqualTo(200);
    assertAll(
        () -> assertThat(List.of(response.as(Brand[].class)))
            .as("brands found")
            .containsExactly(created),
        () -> assertThat(response.header("Accept-Query"))
            .as("Accept-Query header")
            .isEqualTo(JSON));
  }

  /**
   * An empty query document means "no text": every brand, like {@code GET} without {@code q}.
   */
  @Test
  @DisplayName("QUERY /brands/search with an empty JSON body returns all brands")
  @Description("""
      1. Request QUERY /brands/search with the JSON body {}.
      2. Verify the response status is 200.
      3. Verify the seeded brands "ForgeFlex Tools" and "MightyCraft Hardware" are in the result.
      """)
  void querySearchWithEmptyBodyReturnsAllBrandsTest() {
    Response response = brands.querySearch(Map.of());

    assertThat(response.statusCode()).as("QUERY search with an empty body").isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).as("names of the found brands")
        .extracting(Brand::name)
        .contains(SEEDED_BRAND, OTHER_SEEDED_BRAND);
  }

  /**
   * {@code QUERY} bodies must be JSON; the API refuses any other content type.
   */
  @Test
  @DisplayName("QUERY /brands/search returns 415 for a body that is not JSON")
  @Description("""
      1. Request QUERY /brands/search with Content-Type text/plain.
      2. Verify the response status is 415.
      3. Verify the error message says the content type must be application/json.
      """)
  void querySearchRejectsNonJsonBodyTest() {
    Response response = brands.querySearch("q=forge", "text/plain");

    assertThat(response.statusCode()).as("QUERY search with a non-JSON body").isEqualTo(415);
    assertThat(response.jsonPath().getString("message")).as("error message").contains(JSON);
  }

  // ---------------------------------------------------------------- helpers

  /** The unique word the factory puts first in a brand name. */
  private static String firstWord(String name) {
    return name.split(" ")[0];
  }
}
