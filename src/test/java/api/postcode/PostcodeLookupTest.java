package api.postcode;

import api.base.BaseApiTest;
import api.client.PostcodeClient;
import api.model.responses.PostcodeLookupResponse;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of {@code GET /postcode-lookup}, the public address lookup by country and postcode.
 *
 * <p>On the local stand the lookup is a generator, not an external service: it needs no internet,
 * never fails by itself, and always gives the same made-up address for the same country and
 * postcode. So the tests check the shape, the echoed input and that repeatability, never the
 * street or city names themselves.
 */
public class PostcodeLookupTest extends BaseApiTest {

  private static final String BAD_FORMAT =
      "The postal code format is not valid for the selected country.";

  private final PostcodeClient postcodes = new PostcodeClient(SPEC);

  /**
   * A valid lookup returns a complete address and repeats the country and the postcode.
   */
  @Test
  @DisplayName("GET /postcode-lookup returns 200 and a complete address")
  @Description("""
      1. Request GET /postcode-lookup?country=AT&postcode=1010.
      2. Verify the response status is 200.
      3. Verify street, house number, city and state are filled.
      4. Verify country is AT and postcode is 1010, as requested.
      """)
  void lookupReturnsAddressTest() {
    Response response = postcodes.lookup(Map.of("country", "AT", "postcode", "1010"));

    assertThat(response.statusCode()).isEqualTo(200);
    PostcodeLookupResponse address = response.as(PostcodeLookupResponse.class);
    assertAll(
        () -> assertThat(address.street()).isNotBlank(),
        () -> assertThat(address.houseNumber()).isNotBlank(),
        () -> assertThat(address.city()).isNotBlank(),
        () -> assertThat(address.state()).isNotBlank(),
        () -> assertThat(address.country()).isEqualTo("AT"),
        () -> assertThat(address.postcode()).isEqualTo("1010"));
  }

  /**
   * Postcodes of different countries are accepted when they have the shape of that country.
   *
   * @param caseName what is looked up, shown in the test name
   * @param country  the country
   * @param postcode a postcode in the format of that country
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("validPostcodes")
  @DisplayName("GET /postcode-lookup returns 200 for postcodes of several countries")
  @Description("""
      1. Request GET /postcode-lookup with a country and a postcode of its format (the case under
         test).
      2. Verify the response status is 200.
      3. Verify the answer repeats the country and the postcode and has a city.
      """)
  void lookupAcceptsPostcodesOfSeveralCountriesTest(String caseName, String country, String postcode) {
    Response response = postcodes.lookup(Map.of("country", country, "postcode", postcode));

    assertThat(response.statusCode()).isEqualTo(200);
    PostcodeLookupResponse address = response.as(PostcodeLookupResponse.class);
    assertAll(
        () -> assertThat(address.country()).isEqualTo(country),
        () -> assertThat(address.postcode()).isEqualTo(postcode),
        () -> assertThat(address.city()).isNotBlank());
  }

  static Stream<Arguments> validPostcodes() {
    return Stream.of(
        Arguments.of("Netherlands", "NL", "1011AB"),
        Arguments.of("Germany", "DE", "10115"),
        Arguments.of("United States", "US", "10001"),
        Arguments.of("United Kingdom", "GB", "SW1A 1AA"));
  }

  /**
   * The same input always gives the same address, so a checkout can look the city up first.
   */
  @Test
  @DisplayName("GET /postcode-lookup returns the same address for the same input")
  @Description("""
      1. Request GET /postcode-lookup?country=AT&postcode=1010 twice.
      2. Verify both responses have status 200.
      3. Verify both addresses are equal.
      """)
  void lookupIsRepeatableTest() {
    Response first = postcodes.lookup(Map.of("country", "AT", "postcode", "1010"));
    Response second = postcodes.lookup(Map.of("country", "AT", "postcode", "1010"));

    assertThat(first.statusCode()).isEqualTo(200);
    assertThat(second.statusCode()).isEqualTo(200);
    assertThat(second.as(PostcodeLookupResponse.class))
        .isEqualTo(first.as(PostcodeLookupResponse.class));
  }

  /**
   * A house number sent with the request comes back unchanged.
   */
  @Test
  @DisplayName("GET /postcode-lookup returns the requested house number")
  @Description("""
      1. Request GET /postcode-lookup?country=NL&postcode=1011AB&house_number=5.
      2. Verify the response status is 200 and the house number of the answer is 5.
      """)
  void lookupKeepsRequestedHouseNumberTest() {
    Response response = postcodes.lookup(
        Map.of("country", "NL", "postcode", "1011AB", "house_number", "5"));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(PostcodeLookupResponse.class).houseNumber()).isEqualTo("5");
  }

  /**
   * The country code is returned in upper case whatever the case of the request.
   */
  @Test
  @DisplayName("GET /postcode-lookup accepts the country code in lower case")
  @Description("""
      1. Request GET /postcode-lookup?country=at&postcode=1010.
      2. Verify the response status is 200 and the country of the answer is AT.
      """)
  void lookupAcceptsLowerCaseCountryTest() {
    Response response = postcodes.lookup(Map.of("country", "at", "postcode", "1010"));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(PostcodeLookupResponse.class).country()).isEqualTo("AT");
  }

  /**
   * Country and postcode are required; the error names every one that is missing.
   *
   * @param caseName what is missing, shown in the test name
   * @param params   the query parameters that are sent
   * @param missing  the fields the error must name
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("incompleteQueries")
  @DisplayName("GET /postcode-lookup returns 422 when country or postcode is missing")
  @Description("""
      1. Request GET /postcode-lookup without a required parameter (the case under test).
      2. Verify the response status is 422.
      3. Verify 'errors' names exactly the missing fields, each with a message.
      """)
  void lookupWithoutRequiredParameterReturns422Test(
      String caseName, Map<String, String> params, String[] missing) {
    Response response = postcodes.lookup(params);

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("errors")).containsOnlyKeys(missing);
  }

  static Stream<Arguments> incompleteQueries() {
    return Stream.of(
        Arguments.of("country is missing", Map.of("postcode", "1010"), new String[] {"country"}),
        Arguments.of("postcode is missing", Map.of("country", "AT"), new String[] {"postcode"}),
        Arguments.of("both are missing", Map.of(), new String[] {"country", "postcode"}));
  }

  /**
   * A postcode in the shape of another country is refused.
   *
   * @param caseName what is wrong with the postcode, shown in the test name
   * @param postcode the postcode sent together with the country AT
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("postcodesOfWrongFormat")
  @DisplayName("GET /postcode-lookup returns 422 for a postcode that does not fit the country")
  @Description("""
      1. Request GET /postcode-lookup with country AT and a postcode that is not an Austrian one
         (the case under test).
      2. Verify the response status is 422.
      3. Verify the message says the postal code format is not valid for the selected country.
      """)
  void lookupWithWrongPostcodeFormatReturns422Test(String caseName, String postcode) {
    Response response = postcodes.lookup(Map.of("country", "AT", "postcode", postcode));

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getString("message")).isEqualTo(BAD_FORMAT);
  }

  static Stream<Arguments> postcodesOfWrongFormat() {
    return Stream.of(
        Arguments.of("Dutch postcode", "1011AB"),
        Arguments.of("letters only", "ABCD"));
  }

  /**
   * The parameters have a length limit: country 40, postcode 10, house number 10 characters.
   *
   * @param caseName   which parameter is too long, shown in the test name
   * @param params     the query parameters that are sent
   * @param errorField the field the error must name
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("tooLongParameters")
  @DisplayName("GET /postcode-lookup returns 422 for a parameter that is too long")
  @Description("""
      1. Request GET /postcode-lookup with one parameter one character over its limit (the case
         under test).
      2. Verify the response status is 422.
      3. Verify 'errors' has exactly one key, the too long field.
      """)
  void lookupWithTooLongParameterReturns422Test(
      String caseName, Map<String, String> params, String errorField) {
    Response response = postcodes.lookup(params);

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("errors")).containsOnlyKeys(errorField);
  }

  static Stream<Arguments> tooLongParameters() {
    return Stream.of(
        Arguments.of("country has 41 characters",
            Map.of("country", "a".repeat(41), "postcode", "1010"), "country"),
        Arguments.of("postcode has 11 characters",
            Map.of("country", "AT", "postcode", "1".repeat(11)), "postcode"),
        Arguments.of("house_number has 11 characters",
            Map.of("country", "NL", "postcode", "1011AB", "house_number", "1".repeat(11)),
            "house_number"));
  }
}
