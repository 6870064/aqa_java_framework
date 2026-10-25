package api.messages;

import api.base.BaseUserApiTest;
import api.client.MessagesClient;
import api.model.requests.MessageRequest;
import api.model.responses.MessageResponse;
import io.restassured.response.Response;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for the {@code /messages} API tests: the messages client and the creation of
 * messages as a precondition.
 *
 * <p>There is no endpoint to delete a message or a reply, so there is nothing to clean up: the
 * messages stay on the stand until the database is reseeded ({@code migrate:fresh --seed}). Their
 * subjects start with {@code AQA}. The registered users are deleted after the test
 * ({@link BaseUserApiTest}); the messages stay and then belong to nobody. Tests let only the admin
 * write replies, because a user who wrote a reply cannot be deleted any more.
 */
public abstract class BaseMessagesTest extends BaseUserApiTest {

  /** Client of the {@code /messages} endpoints. */
  protected final MessagesClient messages = new MessagesClient(SPEC);

  /**
   * Sends a message as a precondition of a test.
   *
   * @param request message data
   * @param token   access token of the sender, or {@code null} for an anonymous sender
   * @return the stored message as the API returns it
   */
  protected MessageResponse sendMessage(MessageRequest request, String token) {
    Response response = messages.send(request, token);
    assertThat(response.statusCode()).as("precondition: send a message").isEqualTo(200);
    return response.as(MessageResponse.class);
  }
}
