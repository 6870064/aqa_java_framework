package api.client;

import api.model.requests.PaymentRequest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code POST /payment/check} endpoint. Returns raw responses;
 * assertions belong to the tests.
 */
public class PaymentClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public PaymentClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Checks payment details. Nothing is stored, no token is needed.
   *
   * @param payment payment method and its details, serialized to the JSON body
   * @return the raw response of {@code POST /payment/check}: 200 "Payment was successful", or 422
   *         with the invalid details
   */
  public Response check(PaymentRequest payment) {
    return given()
        .spec(spec)
        .body(payment)
        .when()
        .post("/payment/check");
  }
}
