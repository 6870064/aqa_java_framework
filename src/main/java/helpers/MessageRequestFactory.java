package helpers;

import api.model.requests.MessageRequest;

import java.util.UUID;

/**
 * Creates valid {@link MessageRequest}s for {@code POST /messages}.
 *
 * <p>There is no endpoint to delete a message, so every message a test sends stays on the stand
 * until the database is reseeded. To make them easy to find and ignore, the subject always starts
 * with {@code AQA}, and it carries a unique word so a test can recognise its own message among
 * the others. Negative tests build their invalid request from {@link #valid()} and replace the one
 * field under test.
 */
public final class MessageRequestFactory {

  /** Largest subject the API accepts. */
  public static final int MAX_SUBJECT_LENGTH = 120;
  /** Largest message text the API accepts. */
  public static final int MAX_MESSAGE_LENGTH = 250;
  /** Largest sender name the API accepts. */
  public static final int MAX_NAME_LENGTH = 120;

  private MessageRequestFactory() {
  }

  /**
   * A valid message of an anonymous sender: name and email are filled (an anonymous sender has to
   * give both).
   *
   * @return a new request, never {@code null}
   */
  public static MessageRequest valid() {
    return new MessageRequest(
        "AQA Tester",
        "aqa-" + UUID.randomUUID() + "@example.com",
        "AQA " + uniqueWord(),
        "Message sent by an API test");
  }

  /**
   * A valid message of a logged-in user: name and email are left out (not sent), the token says
   * who the sender is.
   *
   * @return a new request, never {@code null}
   */
  public static MessageRequest validWithoutContactData() {
    return valid().withName(null).withEmail(null);
  }

  /**
   * A single word that no other call returns.
   *
   * @return a new unique word, for example {@code aqa3f9c1d2e7b4a}
   */
  public static String uniqueWord() {
    return "aqa" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  /**
   * @param length number of characters
   * @return a string of {@code length} letters {@code a}
   */
  public static String ofLength(int length) {
    return "a".repeat(length);
  }
}
