package api.favorites;

import api.base.BaseUserApiTest;
import api.client.FavoritesClient;
import api.client.ProductsClient;
import api.model.requests.FavoriteRequest;
import api.model.responses.FavoriteResponse;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the {@code /favorites} endpoints: the favorite products of the logged-in user. Every
 * endpoint needs a token.
 *
 * <p>Each test registers its own users ({@link BaseUserApiTest}) and uses seeded products only as
 * targets of a favorite; the seeded customer and the products are never changed. The cleanup
 * removes the favorites and then the users.
 *
 * <p>Known stand defects: a user can read another user's favorite, and {@code DELETE} answers 204
 * for another user's favorite (which it does not delete) and for an unknown id. The tests that
 * expect the correct behaviour are {@link Disabled} with the bug named; enable them when the stand
 * is fixed.
 */
public class FavoritesTest extends BaseUserApiTest {

  private static final String NOT_FOUND = "Requested item not found";

  private final FavoritesClient favorites = new FavoritesClient(SPEC);

  // ---------------------------------------------------------------- GET /favorites

  /**
   * A new user has no favorites.
   */
  @Test
  @DisplayName("GET /favorites returns 200 and an empty list for a new user")
  @Description("""
      1. Register a new user and log in.
      2. Request GET /favorites with the user's token.
      3. Verify the response status is 200 and the list is empty.
      """)
  void getFavoritesOfNewUserIsEmptyTest() {
    String token = tokenOf(registerUser());

    Response response = favorites.getFavorites(token);

    assertThat(response.statusCode()).as("get the favorites").isEqualTo(200);
    assertThat(response.as(FavoriteResponse[].class)).as("favorites of a new user").isEmpty();
  }

  /**
   * The list holds the favorites of the caller only, each with its product.
   */
  @Test
  @DisplayName("GET /favorites lists only the favorites of the logged-in user")
  @Description("""
      1. Register two users. The first adds two products to the favorites, the second adds one of
         the same products.
      2. Request GET /favorites with the token of the first user.
      3. Verify the response status is 200 and the list holds exactly the two favorites of this
         user, each belonging to the user and carrying its product (id and name).
      4. Request GET /favorites with the token of the second user and verify it holds only its
         own single favorite.
      """)
  void getFavoritesListsOnlyOwnFavoritesTest() {
    List<ProductResponse> products = catalogueProducts();
    TestUser first = registerUser();
    TestUser second = registerUser();
    String firstToken = tokenOf(first);
    String secondToken = tokenOf(second);
    addFavorite(products.get(0).id(), firstToken);
    addFavorite(products.get(1).id(), firstToken);
    addFavorite(products.get(0).id(), secondToken);

    Response response = favorites.getFavorites(firstToken);

    assertThat(response.statusCode()).as("get the favorites of the first user").isEqualTo(200);
    List<FavoriteResponse> own = List.of(response.as(FavoriteResponse[].class));
    assertAll(
        () -> assertThat(own).as("product ids of the first user's favorites")
            .extracting(FavoriteResponse::productId)
            .containsExactlyInAnyOrder(products.get(0).id(), products.get(1).id()),
        () -> assertThat(own).as("favorites of the first user").allSatisfy(favorite -> {
          assertThat(favorite.userId()).as("user of the favorite").isEqualTo(first.id());
          assertThat(favorite.product().id()).as("product id inside the favorite")
              .isEqualTo(favorite.productId());
          assertThat(favorite.product().name()).as("product name inside the favorite").isNotBlank();
        }),
        () -> assertThat(List.of(favorites.getFavorites(secondToken).as(FavoriteResponse[].class)))
            .as("product ids of the second user's favorites")
            .extracting(FavoriteResponse::productId).containsExactly(products.get(0).id()));
  }

  // ---------------------------------------------------------------- POST /favorites

  /**
   * A product is added to the favorites of the caller, and the favorite can be read back.
   */
  @Test
  @DisplayName("POST /favorites returns 201 and the created favorite")
  @Description("""
      1. Register a new user and log in.
      2. Send POST /favorites with the id of a catalogue product and the user's token.
      3. Verify the response status is 201.
      4. Verify the body: product_id equals the request, user_id is the user, 'id' is generated.
      5. Read the favorite with GET /favorites/{id} and verify it has the same id, user and
         product.
      6. Verify GET /favorites lists the favorite.
      """)
  void addFavoriteReturnsCreatedFavoriteTest() {
    ProductResponse product = catalogueProducts().get(0);
    TestUser user = registerUser();
    String token = tokenOf(user);

    Response response = favorites.create(new FavoriteRequest(product.id()), token);

    assertThat(response.statusCode()).as("add a favorite").isEqualTo(201);
    FavoriteResponse created = response.as(FavoriteResponse.class);
    assertAll(
        () -> assertThat(created.id()).as("id of the created favorite").isNotBlank(),
        () -> assertThat(created.productId()).as("product of the created favorite")
            .isEqualTo(product.id()),
        () -> assertThat(created.userId())
            .as("user of the created favorite")
            .isEqualTo(user.id()));

    Response read = favorites.getFavorite(created.id(), token);
    assertThat(read.statusCode()).as("get the created favorite").isEqualTo(200);
    assertAll(
        () -> assertThat(read.as(FavoriteResponse.class))
            .as("the read favorite")
            .isEqualTo(created),
        () -> assertThat(List.of(favorites.getFavorites(token).as(FavoriteResponse[].class)))
            .as("ids of the user's favorites")
            .extracting(FavoriteResponse::id).containsExactly(created.id()));
  }

  /**
   * A product can be a favorite of a user only once.
   */
  @Test
  @DisplayName("POST /favorites returns 409 for a product that is already a favorite")
  @Description("""
      1. Register a new user, log in and add a catalogue product to the favorites.
      2. Send POST /favorites with the same product and the same token.
      3. Verify the response status is 409 and the message is "Duplicate Entry".
      4. Verify GET /favorites still holds exactly one favorite.
      """)
  void addDuplicateFavoriteReturns409Test() {
    ProductResponse product = catalogueProducts().get(0);
    String token = tokenOf(registerUser());
    addFavorite(product.id(), token);

    Response response = favorites.create(new FavoriteRequest(product.id()), token);

    assertThat(response.statusCode()).as("add the same favorite again").isEqualTo(409);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).as("error message")
            .isEqualTo("Duplicate Entry"),
        () -> assertThat(favorites.getFavorites(token).as(FavoriteResponse[].class))
            .as("favorites after the rejected request").hasSize(1));
  }

  /**
   * The same product may be a favorite of two different users.
   */
  @Test
  @DisplayName("POST /favorites returns 201 for a product that another user has as favorite")
  @Description("""
      1. Register two users and log in as each.
      2. The first user adds a catalogue product to the favorites.
      3. The second user adds the same product.
      4. Verify the response status is 201 and the favorite belongs to the second user.
      """)
  void sameProductCanBeFavoriteOfTwoUsersTest() {
    ProductResponse product = catalogueProducts().get(0);
    addFavorite(product.id(), tokenOf(registerUser()));
    TestUser second = registerUser();

    Response response = favorites.create(new FavoriteRequest(product.id()), tokenOf(second));

    assertThat(response.statusCode()).as("add a favorite of another user's product")
        .isEqualTo(201);
    assertThat(response.as(FavoriteResponse.class).userId()).as("user of the favorite")
        .isEqualTo(second.id());
  }

  /**
   * After a favorite is deleted the product can be added again.
   */
  @Test
  @DisplayName("POST /favorites returns 201 for a product whose favorite was deleted")
  @Description("""
      1. Register a new user, log in and add a catalogue product to the favorites.
      2. Delete that favorite with DELETE /favorites/{id} (204).
      3. Send POST /favorites with the same product.
      4. Verify the response status is 201 and the new favorite has another id.
      """)
  void favoriteCanBeAddedAgainAfterDeleteTest() {
    ProductResponse product = catalogueProducts().get(0);
    String token = tokenOf(registerUser());
    FavoriteResponse first = addFavorite(product.id(), token);
    assertThat(favorites.delete(first.id(), token).statusCode())
        .as("precondition: delete the favorite").isEqualTo(204);

    Response response = favorites.create(new FavoriteRequest(product.id()), token);

    assertThat(response.statusCode()).as("add the favorite again after the delete")
        .isEqualTo(201);
    assertThat(response.as(FavoriteResponse.class).id()).as("id of the new favorite")
        .isNotEqualTo(first.id());
  }

  /**
   * A missing, empty or unknown product is rejected with 422 on the field {@code product_id}.
   *
   * @param caseName  what is wrong with the request, shown in the test name
   * @param productId the value of {@code product_id}
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidProductIds")
  @DisplayName("POST /favorites returns 422 for an invalid product")
  @Description("""
      1. Register a new user and log in.
      2. Send POST /favorites with an invalid product_id (the case under test).
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key, 'product_id', with at least one message.
      5. Verify GET /favorites is still empty.
      """)
  void addFavoriteWithInvalidProductReturns422Test(String caseName, String productId) {
    String token = tokenOf(registerUser());

    Response response = favorites.create(new FavoriteRequest(productId), token);

    assertThat(response.statusCode()).as("add a favorite with an invalid product (%s)", caseName)
        .isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).as("fields with errors")
            .containsOnlyKeys("product_id"),
        () -> assertThat(response.jsonPath().getList("product_id"))
            .as("error messages of 'product_id'")
            .isNotEmpty(),
        () -> assertThat(favorites.getFavorites(token).as(FavoriteResponse[].class))
            .as("favorites after the rejected request").isEmpty());
  }

  static Stream<Arguments> invalidProductIds() {
    return Stream.of(
        Arguments.of("product_id is null", null),
        Arguments.of("product_id is empty", ""),
        Arguments.of("product does not exist", "no-such-product"));
  }

  // ---------------------------------------------------------------- GET /favorites/{id}

  /**
   * An id that no favorite has is answered with 404 and a message.
   */
  @Test
  @DisplayName("GET /favorites/{id} returns 404 for an unknown id")
  @Description("""
      1. Register a new user and log in.
      2. Request GET /favorites/<id that does not exist> with the user's token.
      3. Verify the response status is 404.
      4. Verify the message is "Requested item not found".
      """)
  void getUnknownFavoriteReturns404Test() {
    String token = tokenOf(registerUser());

    Response response = favorites.getFavorite("no-such-favorite", token);

    assertThat(response.statusCode()).as("get an unknown favorite").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  /**
   * A favorite belongs to its user; another user must not read it. The stand answers 200.
   */
  @Test
  @Disabled("BUG: GET /favorites/{id} returns the favorite of another user (expected 403 or 404)")
  @DisplayName("GET /favorites/{id} refuses a favorite of another user")
  @Description("""
      1. Register two users. The first adds a catalogue product to the favorites.
      2. Request GET /favorites/{id} of that favorite with the token of the second user.
      3. Verify the response status is a client error (4xx).
      """)
  void getFavoriteOfAnotherUserIsRefusedTest() {
    FavoriteResponse favorite = addFavorite(catalogueProducts().get(0).id(), tokenOf(registerUser()));
    String strangerToken = tokenOf(registerUser());

    Response response = favorites.getFavorite(favorite.id(), strangerToken);

    assertThat(response.statusCode()).as("get the favorite of another user")
        .isBetween(400, 499);
  }

  // ---------------------------------------------------------------- DELETE /favorites/{id}

  /**
   * The owner removes a favorite: it is gone for reading and from the list.
   */
  @Test
  @DisplayName("DELETE /favorites/{id} returns 204 and removes the favorite")
  @Description("""
      1. Register a new user, log in and add a catalogue product to the favorites.
      2. Send DELETE /favorites/{id} with the user's token.
      3. Verify the response status is 204 and the body is empty.
      4. Verify GET /favorites/{id} now returns 404.
      5. Verify GET /favorites is empty.
      """)
  void deleteFavoriteRemovesFavoriteTest() {
    String token = tokenOf(registerUser());
    FavoriteResponse favorite = addFavorite(catalogueProducts().get(0).id(), token);

    Response response = favorites.delete(favorite.id(), token);

    assertThat(response.statusCode()).as("delete the favorite").isEqualTo(204);
    assertAll(
        () -> assertThat(response.asString()).as("response body").isEmpty(),
        () -> assertThat(favorites.getFavorite(favorite.id(), token).statusCode())
            .as("get the deleted favorite").isEqualTo(404),
        () -> assertThat(favorites.getFavorites(token).as(FavoriteResponse[].class))
            .as("favorites after the delete").isEmpty());
  }

  /**
   * Another user cannot remove a favorite: whatever the status, the favorite stays.
   */
  @Test
  @DisplayName("DELETE /favorites/{id} does not remove the favorite of another user")
  @Description("""
      1. Register two users. The first adds a catalogue product to the favorites.
      2. Send DELETE /favorites/{id} of that favorite with the token of the second user.
      3. Verify the first user still reads the favorite: GET /favorites/{id} returns 200.
      4. Verify it is still in the list of the first user.
      """)
  void deleteFavoriteOfAnotherUserKeepsFavoriteTest() {
    String ownerToken = tokenOf(registerUser());
    FavoriteResponse favorite = addFavorite(catalogueProducts().get(0).id(), ownerToken);
    String strangerToken = tokenOf(registerUser());

    favorites.delete(favorite.id(), strangerToken);

    assertAll(
        () -> assertThat(favorites.getFavorite(favorite.id(), ownerToken).statusCode())
            .as("get the favorite after another user's delete").isEqualTo(200),
        () -> assertThat(List.of(favorites.getFavorites(ownerToken).as(FavoriteResponse[].class)))
            .as("ids of the owner's favorites")
            .extracting(FavoriteResponse::id).containsExactly(favorite.id()));
  }

  /**
   * Deleting the favorite of another user should be refused; the stand answers 204 (and keeps the
   * favorite).
   */
  @Test
  @Disabled("BUG: DELETE /favorites/{id} of another user's favorite returns 204 (expected 403 or 404)")
  @DisplayName("DELETE /favorites/{id} refuses a favorite of another user")
  @Description("""
      1. Register two users. The first adds a catalogue product to the favorites.
      2. Send DELETE /favorites/{id} of that favorite with the token of the second user.
      3. Verify the response status is a client error (4xx).
      """)
  void deleteFavoriteOfAnotherUserIsRefusedTest() {
    FavoriteResponse favorite = addFavorite(catalogueProducts().get(0).id(), tokenOf(registerUser()));
    String strangerToken = tokenOf(registerUser());

    Response response = favorites.delete(favorite.id(), strangerToken);

    assertThat(response.statusCode()).as("delete the favorite of another user")
        .isBetween(400, 499);
  }

  /**
   * Deleting a favorite that does not exist should be answered with 404; the stand answers 204.
   */
  @Test
  @Disabled("BUG: DELETE /favorites/{unknown id} returns 204 instead of 404")
  @DisplayName("DELETE /favorites/{id} returns 404 for an unknown id")
  @Description("""
      1. Register a new user and log in.
      2. Send DELETE /favorites/<id that does not exist> with the user's token.
      3. Verify the response status is 404.
      4. Verify the message is "Requested item not found".
      """)
  void deleteUnknownFavoriteReturns404Test() {
    String token = tokenOf(registerUser());

    Response response = favorites.delete("no-such-favorite", token);

    assertThat(response.statusCode()).as("delete an unknown favorite").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  // ---------------------------------------------------------------- authentication

  /**
   * Every favorites endpoint refuses a request without a token.
   *
   * @param caseName what is requested, shown in the test name
   * @param request  sends the request without a token
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("requestsWithoutToken")
  @DisplayName("Favorites endpoints return 401 without a token")
  @Description("""
      1. Send the request of the case under test without a token.
      2. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void requestWithoutTokenReturns401Test(String caseName, Function<FavoritesClient, Response> request) {
    Response response = request.apply(favorites);

    assertThat(response.statusCode()).as("%s without a token", caseName).isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo("Unauthorized");
  }

  static Stream<Arguments> requestsWithoutToken() {
    return Stream.of(
        requestWithoutToken("GET /favorites", client -> client.getFavorites(null)),
        requestWithoutToken("POST /favorites",
            client -> client.create(new FavoriteRequest("any-product"), null)),
        requestWithoutToken("GET /favorites/{id}", client -> client.getFavorite("any-id", null)),
        requestWithoutToken("DELETE /favorites/{id}", client -> client.delete("any-id", null)));
  }

  // ---------------------------------------------------------------- helpers

  /** The first two products of the seeded catalogue: targets of favorites, never changed. */
  private static List<ProductResponse> catalogueProducts() {
    ProductPage page = new ProductsClient(SPEC).getProducts(1).as(ProductPage.class);
    assertThat(page.data()).as("seeded catalogue has at least two products").hasSizeGreaterThan(1);
    return page.data().subList(0, 2);
  }

  /** Adds a product to the favorites as a precondition of a test. */
  private FavoriteResponse addFavorite(String productId, String token) {
    Response response = favorites.create(new FavoriteRequest(productId), token);
    assertThat(response.statusCode()).as("precondition: add a favorite").isEqualTo(201);
    return response.as(FavoriteResponse.class);
  }

  private static Arguments requestWithoutToken(
      String caseName, Function<FavoritesClient, Response> request) {
    return Arguments.of(caseName, request);
  }
}
