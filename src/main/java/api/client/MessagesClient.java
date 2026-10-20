package api.client;

import api.model.requests.MessageReplyRequest;
import api.model.requests.MessageRequest;
import api.model.requests.MessageStatusRequest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /messages} endpoints (contact messages). Returns raw
 * responses; assertions belong to the tests.
 *
 * <p>{@code null} instead of an access token sends the request without the {@code Authorization}
 * header, which anonymous senders and negative auth tests use.
 */
public class MessagesClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public MessagesClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Sends a contact message, as a logged-in user or anonymously.
   *
   * @param message message data, serialized to the JSON body
   * @param token   access token of the sender, or {@code null} for an anonymous sender
   * @return the raw response of {@code POST /messages}: 200 with the message, or 422 with the
   *         invalid fields
   */
  public Response send(MessageRequest message, String token) {
    return authorized(token)
        .body(message)
        .when()
        .post("/messages");
  }

  /**
   * Requests one page of messages: all of them for an admin, only the caller's own for a user.
   *
   * @param params query parameters: {@code page}
   * @param token  access token, or {@code null} to send no token
   * @return the raw response of {@code GET /messages}: 200 with a page, or 401
   */
  public Response getMessages(Map<String, ?> params, String token) {
    return authorized(token)
        .queryParams(params)
        .when()
        .get("/messages");
  }

  /**
   * Requests one message with its replies.
   *
   * @param id    message id
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /messages/{id}}: 200, or 401
   */
  public Response getMessage(String id, String token) {
    return authorized(token)
        .when()
        .get("/messages/{id}", id);
  }

  /**
   * Replies to a message.
   *
   * @param id    message id
   * @param reply reply data, serialized to the JSON body
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code POST /messages/{id}/reply}: 201 with the reply, 422 for an
   *         invalid text, or 401
   */
  public Response reply(String id, MessageReplyRequest reply, String token) {
    return authorized(token)
        .body(reply)
        .when()
        .post("/messages/{id}/reply", id);
  }

  /**
   * Sets the status of a message.
   *
   * @param id     message id
   * @param status new status, serialized to the JSON body
   * @param token  access token, or {@code null} to send no token
   * @return the raw response of {@code PUT /messages/{id}/status}: 200 with
   *         {@code {"success":true}}, 422 for an invalid status, 404 for an unknown id, or 401
   */
  public Response updateStatus(String id, MessageStatusRequest status, String token) {
    return authorized(token)
        .body(status)
        .when()
        .put("/messages/{id}/status", id);
  }

  /**
   * Attaches a file to a message. The endpoint needs no token.
   *
   * @param id       message id
   * @param partName name of the multipart field; the API reads the field {@code file}
   * @param fileName file name sent with the part, its extension is checked
   * @param content  file content; the API accepts only an empty file
   * @return the raw response of {@code POST /messages/{id}/attach-file}: 200 with
   *         {@code {"success":true}}, or 400 with a list of {@code errors}
   */
  public Response attachFile(String id, String partName, String fileName, byte[] content) {
    return given()
        .spec(spec)
        .contentType(ContentType.MULTIPART)
        .multiPart(partName, fileName, content, "text/plain")
        .when()
        .post("/messages/{id}/attach-file", id);
  }

  /**
   * Sends {@code attach-file} with a multipart body that has no file at all, only a text field.
   *
   * @param id message id
   * @return the raw response of {@code POST /messages/{id}/attach-file}: 400 "No file attached."
   */
  public Response attachNoFile(String id) {
    return given()
        .spec(spec)
        .contentType(ContentType.MULTIPART)
        .multiPart("comment", "no file here")
        .when()
        .post("/messages/{id}/attach-file", id);
  }

  private RequestSpecification authorized(String token) {
    RequestSpecification request = given().spec(spec);
    return token == null ? request : request.auth().oauth2(token);
  }
}
