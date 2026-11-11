package api.messages;

import api.base.BaseUserApiTest;
import api.model.requests.MessageRequest;
import api.model.responses.MessagePage;
import api.model.responses.MessageResponse;
import helpers.MessageRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the read endpoints of {@code /messages}: the list ({@code GET /messages}, all messages
 * for an admin, the caller's own for a user) and one message with its replies. Both need a token.
 *
 * <p>Each test registers its own users ({@link BaseUserApiTest}) and sends its own messages; the
 * messages cannot be deleted (see {@link BaseMessagesTest}). The list of an admin holds every
 * message of the stand, so the tests look for their message by id, never by count.
 *
 * <p>Known stand defect: the message of another user, and an unknown id, are answered with 200 and
 * an empty array instead of 403 or 404. The tests that expect the correct behaviour are
 * {@link Disabled} with the bug named; enable them when the stand is fixed.
 */
public class MessagesReadTest extends BaseMessagesTest {

  // ---------------------------------------------------------------- GET /messages

  /**
   * A user who sent nothing has an empty list.
   */
  @Test
  @DisplayName("GET /messages returns 200 and an empty page for a user without messages")
  @Description("""
      1. Register a new user and log in.
      2. Request GET /messages with the user's token.
      3. Verify the response status is 200, 'data' is empty, total is 0 and from and to are null.
      """)
  void getMessagesOfNewUserIsEmptyTest() {
    String token = tokenOf(registerUser());

    Response response = messages.getMessages(Map.of(), token);

    assertThat(response.statusCode()).isEqualTo(200);
    MessagePage page = response.as(MessagePage.class);
    assertAll(
        () -> assertThat(page.data()).isEmpty(),
        () -> assertThat(page.total()).isZero(),
        () -> assertThat(page.from()).isNull(),
        () -> assertThat(page.to()).isNull());
  }

  /**
   * A user sees the own messages only, in a page with the paging metadata.
   */
  @Test
  @DisplayName("GET /messages returns only the messages of the logged-in user")
  @Description("""
      1. Register two users. The first sends two messages, the second sends one.
      2. Request GET /messages with the token of the first user.
      3. Verify the response status is 200 and the page holds exactly the two messages of the
         first user, each with the user as sender.
      4. Verify the paging: current_page 1, per_page 15, from 1, to 2, last_page 1, total 2.
      5. Request GET /messages with the token of the second user and verify it holds only its own
         single message.
      """)
  void getMessagesListsOnlyOwnMessagesTest() {
    TestUser first = registerUser();
    TestUser second = registerUser();
    String firstToken = tokenOf(first);
    String secondToken = tokenOf(second);
    MessageResponse firstA = sendMessage(MessageRequestFactory.validWithoutContactData(), firstToken);
    MessageResponse firstB = sendMessage(MessageRequestFactory.validWithoutContactData(), firstToken);
    MessageResponse other = sendMessage(MessageRequestFactory.validWithoutContactData(), secondToken);

    Response response = messages.getMessages(Map.of(), firstToken);

    assertThat(response.statusCode()).isEqualTo(200);
    MessagePage page = response.as(MessagePage.class);
    assertAll(
        () -> assertThat(page.data()).extracting(MessageResponse::id)
            .containsExactlyInAnyOrder(firstA.id(), firstB.id()),
        () -> assertThat(page.data())
            .allSatisfy(message -> assertThat(message.userId()).isEqualTo(first.id())),
        () -> assertThat(page.currentPage()).isEqualTo(1),
        () -> assertThat(page.perPage()).isEqualTo(15),
        () -> assertThat(page.from()).isEqualTo(1),
        () -> assertThat(page.to()).isEqualTo(2),
        () -> assertThat(page.lastPage()).isEqualTo(1),
        () -> assertThat(page.total()).isEqualTo(2),
        () -> assertThat(messages.getMessages(Map.of(), secondToken).as(MessagePage.class).data())
            .extracting(MessageResponse::id).containsExactly(other.id()));
  }

  /**
   * A page after the last one is not an error: it is simply empty.
   */
  @Test
  @DisplayName("GET /messages returns 200 and an empty page beyond the last page")
  @Description("""
      1. Register a new user, log in and send one message.
      2. Request GET /messages?page=2 with the user's token.
      3. Verify the response status is 200 and current_page is 2.
      4. Verify 'data' is empty while total is still 1.
      """)
  void getMessagesPageBeyondLastIsEmptyTest() {
    String token = tokenOf(registerUser());
    sendMessage(MessageRequestFactory.validWithoutContactData(), token);

    Response response = messages.getMessages(Map.of("page", 2), token);

    assertThat(response.statusCode()).isEqualTo(200);
    MessagePage page = response.as(MessagePage.class);
    assertAll(
        () -> assertThat(page.currentPage()).isEqualTo(2),
        () -> assertThat(page.data()).isEmpty(),
        () -> assertThat(page.total()).isEqualTo(1));
  }

  /**
   * An admin sees the messages of every sender: users and anonymous visitors.
   */
  @Test
  @DisplayName("GET /messages returns the messages of all senders to an admin")
  @Description("""
      1. Register a new user, log in and send a message. Send another message anonymously.
      2. Request GET /messages with the admin token.
      3. Verify the response status is 200.
      4. Verify both new messages are on the first page (newest first), the user's one with the
         user as sender (user_id and email) and the anonymous one without a user.
      """)
  void adminSeesMessagesOfAllSendersTest() {
    TestUser user = registerUser();
    MessageResponse ofUser = sendMessage(MessageRequestFactory.validWithoutContactData(), tokenOf(user));
    MessageResponse anonymous = sendMessage(MessageRequestFactory.valid(), null);

    Response response = messages.getMessages(Map.of(), adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    MessagePage page = response.as(MessagePage.class);
    assertAll(
        () -> assertThat(page.data()).filteredOn(message -> message.id().equals(ofUser.id()))
            .singleElement().satisfies(found -> {
              assertThat(found.userId()).isEqualTo(user.id());
              assertThat(found.user().email()).isEqualTo(user.email());
            }),
        () -> assertThat(page.data()).filteredOn(message -> message.id().equals(anonymous.id()))
            .singleElement().satisfies(found -> {
              assertThat(found.userId()).isNull();
              assertThat(found.user()).isNull();
            }));
  }

  /**
   * The list is not public.
   */
  @Test
  @DisplayName("GET /messages returns 401 without a token")
  @Description("""
      1. Request GET /messages without a token.
      2. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void getMessagesWithoutTokenReturns401Test() {
    Response response = messages.getMessages(Map.of(), null);

    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized");
  }

  // ---------------------------------------------------------------- GET /messages/{id}

  /**
   * The sender reads the message with the sender data and an empty list of replies.
   */
  @Test
  @DisplayName("GET /messages/{id} returns 200 and the message to its sender")
  @Description("""
      1. Register a new user, log in and send a message.
      2. Request GET /messages/{id} with the user's token.
      3. Verify the response status is 200.
      4. Verify id, subject and text equal the sent ones, the status is NEW and the creation time
         is set.
      5. Verify the sender is the user (user_id and email) and 'replies' is empty.
      """)
  void getMessageReturnsMessageToSenderTest() {
    TestUser user = registerUser();
    String token = tokenOf(user);
    MessageRequest request = MessageRequestFactory.validWithoutContactData();
    MessageResponse sent = sendMessage(request, token);

    Response response = messages.getMessage(sent.id(), token);

    assertThat(response.statusCode()).isEqualTo(200);
    MessageResponse message = response.as(MessageResponse.class);
    assertAll(
        () -> assertThat(message.id()).isEqualTo(sent.id()),
        () -> assertThat(message.subject()).isEqualTo(request.subject()),
        () -> assertThat(message.message()).isEqualTo(request.message()),
        () -> assertThat(message.status()).isEqualTo("NEW"),
        () -> assertThat(message.createdAt()).isNotBlank(),
        () -> assertThat(message.userId()).isEqualTo(user.id()),
        () -> assertThat(message.user().email()).isEqualTo(user.email()),
        () -> assertThat(message.replies()).isEmpty());
  }

  /**
   * An admin reads any message, also one of an anonymous sender.
   */
  @Test
  @DisplayName("GET /messages/{id} returns 200 and the message of any sender to an admin")
  @Description("""
      1. Register a new user and send a message as that user. Send another message anonymously,
         with a name and an email.
      2. Request both with GET /messages/{id} and the admin token.
      3. Verify both responses have status 200.
      4. Verify the user's message has the user as sender.
      5. Verify the anonymous message has the sent name and email and no user.
      """)
  void adminReadsMessageOfAnySenderTest() {
    TestUser user = registerUser();
    MessageResponse ofUser = sendMessage(MessageRequestFactory.validWithoutContactData(), tokenOf(user));
    MessageRequest anonymousRequest = MessageRequestFactory.valid();
    MessageResponse anonymous = sendMessage(anonymousRequest, null);
    String adminToken = adminToken();

    Response userResponse = messages.getMessage(ofUser.id(), adminToken);
    Response anonymousResponse = messages.getMessage(anonymous.id(), adminToken);

    assertThat(userResponse.statusCode()).isEqualTo(200);
    assertAll(
        () -> assertThat(userResponse.as(MessageResponse.class).user().email())
            .isEqualTo(user.email()),
        () -> assertThat(anonymousResponse.statusCode()).isEqualTo(200));
    MessageResponse found = anonymousResponse.as(MessageResponse.class);
    assertAll(
        () -> assertThat(found.name()).isEqualTo(anonymousRequest.name()),
        () -> assertThat(found.email()).isEqualTo(anonymousRequest.email()),
        () -> assertThat(found.user()).isNull());
  }

  /**
   * One message is not public either.
   */
  @Test
  @DisplayName("GET /messages/{id} returns 401 without a token")
  @Description("""
      1. Send a message anonymously.
      2. Request GET /messages/{id} without a token.
      3. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void getMessageWithoutTokenReturns401Test() {
    MessageResponse sent = sendMessage(MessageRequestFactory.valid(), null);

    Response response = messages.getMessage(sent.id(), null);

    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized");
  }

  /**
   * A message belongs to its sender; another user must not read it. The stand answers 200 with an
   * empty array.
   */
  @Test
  @Disabled("BUG: GET /messages/{id} of another user's message returns 200 and [] (expected 403 or 404)")
  @DisplayName("GET /messages/{id} refuses the message of another user")
  @Description("""
      1. Register two users. The first sends a message.
      2. Request GET /messages/{id} of that message with the token of the second user.
      3. Verify the response status is a client error (4xx).
      """)
  void getMessageOfAnotherUserIsRefusedTest() {
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(),
        tokenOf(registerUser()));
    String strangerToken = tokenOf(registerUser());

    Response response = messages.getMessage(sent.id(), strangerToken);

    assertThat(response.statusCode()).isBetween(400, 499);
  }

  /**
   * An id that no message has should be answered with 404, like the other endpoints; the stand
   * answers 200 with an empty array.
   */
  @Test
  @Disabled("BUG: GET /messages/{unknown id} returns 200 and [] instead of 404")
  @DisplayName("GET /messages/{id} returns 404 for an unknown id")
  @Description("""
      1. Request GET /messages/<id that does not exist> with the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void getUnknownMessageReturns404Test() {
    Response response = messages.getMessage("no-such-message", adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Requested item not found");
  }
}
