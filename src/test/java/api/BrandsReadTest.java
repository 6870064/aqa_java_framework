package api;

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
  void getBrandsReturnsAllBrands() {
    Response response = brands.getBrands();

    assertThat(response.statusCode()).isEqualTo(200);
    List<Brand> all = List.of(response.as(Brand[].class));
    assertThat(all).allSatisfy(brand -> {
      assertThat(brand.id()).isNotBlank();
      assertThat(brand.name()).isNotBlank();
      assertThat(brand.slug()).isNotBlank();
    });
    assertThat(all).extracting(Brand::name).contains(SEEDED_BRAND, OTHER_SEEDED_BRAND);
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
  void getBrandsListsCreatedBrand() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.getBrands();

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).contains(created);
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
  void getBrandReturnsBrand() {
    BrandRequest request = BrandRequestFactory.valid();
    Brand created = createBrand(request);

    Response response = brands.getBrand(created.id());

    assertThat(response.statusCode()).isEqualTo(200);
    Brand brand = response.as(Brand.class);
    assertThat(brand.id()).isEqualTo(created.id());
    assertThat(brand.name()).isEqualTo(request.name());
    assertThat(brand.slug()).isEqualTo(request.slug());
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
  void getUnknownBrandReturns404() {
    Response response = brands.getBrand("no-such-brand");

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Requested item not found");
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
  void searchFindsBrandByName() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.search(Map.of("q", firstWord(created.name())));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).containsExactly(created);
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
  void searchIgnoresCase() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.search(Map.of("q", firstWord(created.name()).toUpperCase()));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).containsExactly(created);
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
  void searchWithShortQueryMatchesSubstring() {
    Response response = brands.search(Map.of("q", "ool"));

    assertThat(response.statusCode()).isEqualTo(200);
    List<Brand> found = List.of(response.as(Brand[].class));
    assertThat(found).extracting(Brand::name)
        .allSatisfy(name -> assertThat(name.toLowerCase()).contains("ool"))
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
  void searchWithoutMatchReturnsEmptyArray() {
    Response response = brands.search(Map.of("q", "zzzzzzzz"));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(Brand[].class)).isEmpty();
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
  void searchWithoutTextReturnsAllBrands(String caseName, Map<String, String> params) {
    Response response = brands.search(params);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).extracting(Brand::name)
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
  void searchWithSpecialCharactersDoesNotFail(String query) {
    Response response = brands.search(Map.of("q", query));

    assertThat(response.statusCode()).isEqualTo(200);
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
  void searchDoesNotReturnDeletedBrand() {
    Brand created = createBrand(BrandRequestFactory.valid());
    String word = firstWord(created.name());
    assertThat(brands.search(Map.of("q", word)).as(Brand[].class)).containsExactly(created);
    assertThat(brands.delete(created.id(), adminToken()).statusCode()).isEqualTo(204);

    Response response = brands.search(Map.of("q", word));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(Brand[].class)).isEmpty();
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
  void querySearchMatchesGet() {
    Brand created = createBrand(BrandRequestFactory.valid());

    Response response = brands.querySearch(Map.of("q", firstWord(created.name())));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).containsExactly(created);
    assertThat(response.header("Accept-Query")).isEqualTo(JSON);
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
  void querySearchWithEmptyBodyReturnsAllBrands() {
    Response response = brands.querySearch(Map.of());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(List.of(response.as(Brand[].class))).extracting(Brand::name)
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
  void querySearchRejectsNonJsonBody() {
    Response response = brands.querySearch("q=forge", "text/plain");

    assertThat(response.statusCode()).isEqualTo(415);
    assertThat(response.jsonPath().getString("message")).contains(JSON);
  }

  // ---------------------------------------------------------------- helpers

  /** The unique word the factory puts first in a brand name. */
  private static String firstWord(String name) {
    return name.split(" ")[0];
  }
}
