package api.client;

import api.model.requests.CartCreateRequest;
import api.model.requests.CartItemRequest;
import io.qameta.allure.Step;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /carts} endpoints. Returns raw responses; assertions belong
 * to the tests.
 *
 * <p>Carts are anonymous: no endpoint checks a token, so the methods take none. The overloads
 * that take a {@link Map} send a body the typed requests cannot express (a text where a number
 * belongs), for validation tests.
 */
public class CartsClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public CartsClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Creates an empty cart without coordinates.
   *
   * @return the raw response of {@code POST /carts}: 201 with {@code {"id": ...}}
   */
  @Step("Create a cart")
  public Response create() {
    return given()
        .spec(spec)
        .when()
        .post("/carts");
  }

  /**
   * Creates an empty cart that remembers the customer's coordinates.
   *
   * @param request coordinates, serialized to the JSON body
   * @return the raw response of {@code POST /carts}: 201 with {@code {"id": ...}}
   */
  @Step("Create a cart with coordinates")
  public Response create(CartCreateRequest request) {
    return given()
        .spec(spec)
        .body(request)
        .when()
        .post("/carts");
  }

  /**
   * Creates a cart with an arbitrary body, to check how the API treats values of a wrong type.
   *
   * @param body body serialized to JSON
   * @return the raw response of {@code POST /carts}
   */
  @Step("Create a cart with a raw body")
  public Response create(Map<String, ?> body) {
    return given()
        .spec(spec)
        .body(body)
        .when()
        .post("/carts");
  }

  /**
   * Requests a cart with its items.
   *
   * @param cartId cart id
   * @return the raw response of {@code GET /carts/{cartId}}: 200, or 404 for an unknown id
   */
  @Step("Get the cart '{cartId}'")
  public Response getCart(String cartId) {
    return given()
        .spec(spec)
        .when()
        .get("/carts/{cartId}", cartId);
  }

  /**
   * Adds a product to a cart; the quantity is added to the one already in the cart.
   *
   * @param cartId cart id
   * @param item   product and quantity, serialized to the JSON body
   * @return the raw response of {@code POST /carts/{cartId}}: 200, 422 for invalid fields, 400
   *         for a broken business rule, or 404 for an unknown cart
   */
  @Step("Add an item to the cart '{cartId}'")
  public Response addItem(String cartId, CartItemRequest item) {
    return given()
        .spec(spec)
        .body(item)
        .when()
        .post("/carts/{cartId}", cartId);
  }

  /**
   * Adds a product to a cart with an arbitrary body, to check how the API treats values of a
   * wrong type.
   *
   * @param cartId cart id
   * @param body   body serialized to JSON
   * @return the raw response of {@code POST /carts/{cartId}}
   */
  @Step("Add an item to the cart '{cartId}' with a raw body")
  public Response addItem(String cartId, Map<String, ?> body) {
    return given()
        .spec(spec)
        .body(body)
        .when()
        .post("/carts/{cartId}", cartId);
  }

  /**
   * Sets the quantity of a product that is in a cart.
   *
   * @param cartId cart id
   * @param item   product and new quantity, serialized to the JSON body
   * @return the raw response of {@code PUT /carts/{cartId}/product/quantity}: 200, 422 for invalid
   *         fields, 400 for a broken business rule, or 404 for an unknown cart
   */
  @Step("Set the item quantity in the cart '{cartId}'")
  public Response updateQuantity(String cartId, CartItemRequest item) {
    return given()
        .spec(spec)
        .body(item)
        .when()
        .put("/carts/{cartId}/product/quantity", cartId);
  }

  /**
   * Sets the quantity with an arbitrary body, to check how the API treats values of a wrong type.
   *
   * @param cartId cart id
   * @param body   body serialized to JSON
   * @return the raw response of {@code PUT /carts/{cartId}/product/quantity}
   */
  @Step("Set the item quantity in the cart '{cartId}' with a raw body")
  public Response updateQuantity(String cartId, Map<String, ?> body) {
    return given()
        .spec(spec)
        .body(body)
        .when()
        .put("/carts/{cartId}/product/quantity", cartId);
  }

  /**
   * Removes a product from a cart.
   *
   * @param cartId    cart id
   * @param productId id of the product to remove
   * @return the raw response of {@code DELETE /carts/{cartId}/product/{productId}}: 204 (also when
   *         the product is not in the cart), or 404 for an unknown cart
   */
  @Step("Remove the product '{productId}' from the cart '{cartId}'")
  public Response removeProduct(String cartId, String productId) {
    return given()
        .spec(spec)
        .when()
        .delete("/carts/{cartId}/product/{productId}", cartId, productId);
  }

  /**
   * Deletes a cart with all its items.
   *
   * @param cartId cart id
   * @return the raw response of {@code DELETE /carts/{cartId}}: 204, or 404 for an unknown id
   */
  @Step("Delete the cart '{cartId}'")
  public Response delete(String cartId) {
    return given()
        .spec(spec)
        .when()
        .delete("/carts/{cartId}", cartId);
  }
}
