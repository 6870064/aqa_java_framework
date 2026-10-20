package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Request body of {@code POST /messages} (a contact message).
 *
 * <p>{@code subject} and {@code message} are required; a field set to {@code null} is sent as
 * {@code null}, so negative tests can use it. {@code name} and {@code email} are optional for a
 * logged-in user, who is identified by the token, and are left out of the JSON when {@code null}.
 * An anonymous sender has to give both (the stand answers 500 if one is missing).
 *
 * @param name    sender name, up to 120 characters, optional for a logged-in user
 * @param email   sender email, optional for a logged-in user
 * @param subject subject, up to 120 characters, no subscript or superscript characters
 * @param message text, up to 250 characters, no subscript or superscript characters
 */
public record MessageRequest(
    @JsonInclude(JsonInclude.Include.NON_NULL) String name,
    @JsonInclude(JsonInclude.Include.NON_NULL) String email,
    String subject,
    String message) {

  /**
   * @param name new name, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the name replaced
   */
  public MessageRequest withName(String name) {
    return new MessageRequest(name, email, subject, message);
  }

  /**
   * @param email new email, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the email replaced
   */
  public MessageRequest withEmail(String email) {
    return new MessageRequest(name, email, subject, message);
  }

  /**
   * @param subject new subject, may be {@code null}
   * @return a copy of this request with only the subject replaced
   */
  public MessageRequest withSubject(String subject) {
    return new MessageRequest(name, email, subject, message);
  }

  /**
   * @param message new text, may be {@code null}
   * @return a copy of this request with only the text replaced
   */
  public MessageRequest withMessage(String message) {
    return new MessageRequest(name, email, subject, message);
  }
}
