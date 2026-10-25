package api.client;

import api.model.requests.InvoicePatchRequest;
import api.model.requests.InvoiceRequest;
import api.model.requests.InvoiceStatusRequest;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /invoices} endpoints. Returns raw responses; assertions
 * belong to the tests.
 *
 * <p>Except {@link #createGuest(InvoiceRequest)} every endpoint needs a token; {@code null} sends
 * the request without the {@code Authorization} header, which negative auth tests use. The PDF
 * endpoints take the invoice NUMBER ({@code INV-...}), all others the invoice ID.
 */
public class InvoicesClient {

  /** HTTP method of the Toolshop "query with a body" endpoints (RFC 10008). */
  private static final String QUERY = "QUERY";

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public InvoicesClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Creates an invoice for a cart.
   *
   * @param invoice invoice data, serialized to the JSON body
   * @param token   access token of the buyer, or {@code null} to send no token
   * @return the raw response of {@code POST /invoices}: 201 with the invoice, 422 for invalid data,
   *         or 401
   */
  @Step("Create an invoice")
  public Response create(
      @Param(mode = Mode.HIDDEN) InvoiceRequest invoice, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(invoice)
        .when()
        .post("/invoices");
  }

  /**
   * Creates an invoice of a guest, who has no account. No token is needed.
   *
   * @param invoice invoice data with the guest fields, serialized to the JSON body
   * @return the raw response of {@code POST /invoices/guest}: 201 with the invoice, or 422
   */
  @Step("Create a guest invoice")
  public Response createGuest(@Param(mode = Mode.HIDDEN) InvoiceRequest invoice) {
    return given()
        .spec(spec)
        .body(invoice)
        .when()
        .post("/invoices/guest");
  }

  /**
   * Requests one page of invoices: all for an admin, the caller's own for a user.
   *
   * @param params query parameters: {@code page}
   * @param token  access token, or {@code null} to send no token
   * @return the raw response of {@code GET /invoices}: 200 with a page, or 401
   */
  @Step("Get the invoices")
  public Response getInvoices(Map<String, ?> params, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .queryParams(params)
        .when()
        .get("/invoices");
  }

  /**
   * Requests one invoice with its lines and payment.
   *
   * @param id    invoice id
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /invoices/{id}}: 200 for the buyer and an admin, 404 for
   *         anybody else or an unknown id, or 401
   */
  @Step("Get the invoice '{id}'")
  public Response getInvoice(String id, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .when()
        .get("/invoices/{id}", id);
  }

  /**
   * Replaces the address and payment of an invoice. Only the buyer may do it.
   *
   * @param id      invoice id
   * @param invoice new data, serialized to the JSON body
   * @param token   access token, or {@code null} to send no token
   * @return the raw response of {@code PUT /invoices/{id}}: 200 {@code {"success":true}}, 422, 404
   *         for anybody but the buyer, or 401
   */
  @Step("Replace the invoice '{id}'")
  public Response update(
      String id, @Param(mode = Mode.HIDDEN) InvoiceRequest invoice,
      @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(invoice)
        .when()
        .put("/invoices/{id}", id);
  }

  /**
   * Replaces an invoice with a body that is not an {@link InvoiceRequest}, for example one with
   * extra fields.
   *
   * @param id    invoice id
   * @param body  body, serialized to JSON
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code PUT /invoices/{id}}
   */
  @Step("Replace the invoice '{id}' with a raw body")
  public Response update(
      String id, @Param(mode = Mode.HIDDEN) Map<String, ?> body,
      @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(body)
        .when()
        .put("/invoices/{id}", id);
  }

  /**
   * Changes only the given fields of an invoice. Only the buyer may do it.
   *
   * @param id      invoice id
   * @param changes fields to change, serialized to the JSON body
   * @param token   access token, or {@code null} to send no token
   * @return the raw response of {@code PATCH /invoices/{id}}: 200 {@code {"success":true}}, 422,
   *         404 for anybody but the buyer, or 401
   */
  @Step("Patch the invoice '{id}'")
  public Response patch(
      String id, InvoicePatchRequest changes, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(changes)
        .when()
        .patch("/invoices/{id}", id);
  }

  /**
   * Sets the order status of an invoice.
   *
   * @param id     invoice id
   * @param status new status and optional note, serialized to the JSON body
   * @param token  access token, or {@code null} to send no token
   * @return the raw response of {@code PUT /invoices/{id}/status}: 200 {@code {"success":true}},
   *         422 for an invalid status or note, 404 for an unknown id, or 401
   */
  @Step("Set the status of the invoice '{id}'")
  public Response updateStatus(
      String id, InvoiceStatusRequest status, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(status)
        .when()
        .put("/invoices/{id}/status", id);
  }

  /**
   * Searches invoices by number, street or status.
   *
   * @param params query parameters: {@code q}
   * @param token  access token, or {@code null} to send no token
   * @return the raw response of {@code GET /invoices/search}: 200 with a page, or 401
   */
  @Step("Search invoices")
  public Response search(Map<String, ?> params, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .queryParams(params)
        .when()
        .get("/invoices/search");
  }

  /**
   * Searches invoices with the HTTP {@code QUERY} method: the parameters of
   * {@link #search(Map, String)} in a JSON body.
   *
   * @param body  query document, serialized to the JSON body
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code QUERY /invoices/search}: 200 with a page, or 401
   */
  @Step("QUERY-search invoices")
  public Response querySearch(
      @Param(mode = Mode.HIDDEN) Map<String, ?> body, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .body(body)
        .when()
        .request(QUERY, "/invoices/search");
  }

  /**
   * Sends {@code QUERY /invoices/search} with a raw body and a content type of the caller's choice,
   * to check how the API treats a body that is not JSON.
   *
   * @param rawBody     body sent as is
   * @param contentType content type of the body
   * @param token       access token, or {@code null} to send no token
   * @return the raw response of {@code QUERY /invoices/search}: 415 unless the type is JSON
   */
  @Step("QUERY-search invoices with the content type '{contentType}'")
  public Response querySearch(
      String rawBody, String contentType, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .contentType(contentType)
        .body(rawBody)
        .when()
        .request(QUERY, "/invoices/search");
  }

  /**
   * Downloads the PDF of an invoice, if it has been generated already.
   *
   * @param invoiceNumber invoice NUMBER such as {@code INV-2026000004}, not the id
   * @param token         access token, or {@code null} to send no token
   * @return the raw response of {@code GET /invoices/{number}/download-pdf}: 200 with
   *         {@code application/pdf}, 404 while there is no PDF, or 401
   */
  @Step("Download the PDF of the invoice '{invoiceNumber}'")
  public Response downloadPdf(String invoiceNumber, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .when()
        .get("/invoices/{number}/download-pdf", invoiceNumber);
  }

  /**
   * Requests the state of the PDF generation of an invoice.
   *
   * @param invoiceNumber invoice NUMBER such as {@code INV-2026000004}, not the id
   * @param token         access token, or {@code null} to send no token
   * @return the raw response of {@code GET /invoices/{number}/download-pdf-status}: 200 with the
   *         status, 400 {@code NOT_INITIATED} while no PDF is planned, or 401
   */
  @Step("Get the PDF status of the invoice '{invoiceNumber}'")
  public Response pdfStatus(String invoiceNumber, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .when()
        .get("/invoices/{number}/download-pdf-status", invoiceNumber);
  }

  private RequestSpecification authorized(String token) {
    RequestSpecification request = given().spec(spec);
    return token == null ? request : request.auth().oauth2(token);
  }
}
