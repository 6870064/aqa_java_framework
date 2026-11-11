package api.messages;

import api.base.BaseUserApiTest;
import api.model.requests.MessageReplyRequest;
import api.model.requests.MessageRequest;
import api.model.requests.MessageStatusRequest;
import api.model.responses.MessagePage;
import api.model.responses.MessageResponse;
import api.model.responses.ReplyResponse;
import config.Config;
import helpers.MessageRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static helpers.MessageRequestFactory.MAX_MESSAGE_LENGTH;
import static helpers.MessageRequestFactory.MAX_NAME_LENGTH;
import static helpers.MessageRequestFactory.MAX_SUBJECT_LENGTH;
import static helpers.MessageRequestFactory.ofLength;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the write endpoints of {@code /messages}: sending a contact message ({@code POST},
 * public), attaching a file (public), replying and setting the status (token needed).
 *
 * <p>Every test sends its own messages and registers its own users ({@link BaseUserApiTest}). A
 * message cannot be deleted, so each test leaves its message on the stand (subject starts with
 * {@code AQA}); only the admin writes replies, because a user who wrote a reply cannot be deleted.
 *
 * <p>Known stand defects: an anonymous message without name or email gives 500 (and is stored
 * anyway), a name of more than 60 characters gives 500 although 120 is allowed, any logged-in user
 * can reply to any message and change any status, a reply to an unknown message gives 500, and a
 * file is "attached" to an unknown message with 200. The tests
 * that expect the correct behaviour are {@link Disabled} with the bug named; enable them when the
 * stand is fixed.
 */
public class MessagesWriteTest extends BaseMessagesTest {

  private static final String NOT_FOUND = "Requested item not found";

  // ---------------------------------------------------------------- POST /messages

  /**
   * An anonymous visitor sends a message with name and email; an admin can read it.
   */
  @Test
  @DisplayName("POST /messages returns 200 and the stored message for an anonymous sender")
  @Description("""
      1. Build a valid message with a name, an email, a subject and a text.
      2. Send POST /messages without a token.
      3. Verify the response status is 200.
      4. Verify the body: name, email, subject and text equal the request, the status is NEW,
         'id' and 'created_at' are generated and there is no user_id.
      5. Read the message with GET /messages/{id} and the admin token and verify the same subject.
      """)
  void sendMessageAsAnonymousTest() {
    MessageRequest request = MessageRequestFactory.valid();

    Response response = messages.send(request, null);

    assertThat(response.statusCode()).isEqualTo(200);
    MessageResponse sent = response.as(MessageResponse.class);
    assertAll(
        () -> assertThat(sent.name()).isEqualTo(request.name()),
        () -> assertThat(sent.email()).isEqualTo(request.email()),
        () -> assertThat(sent.subject()).isEqualTo(request.subject()),
        () -> assertThat(sent.message()).isEqualTo(request.message()),
        () -> assertThat(sent.status()).isEqualTo("NEW"),
        () -> assertThat(sent.id()).isNotBlank(),
        () -> assertThat(sent.createdAt()).isNotBlank(),
        () -> assertThat(sent.userId()).isNull(),
        () -> assertThat(
                messages.getMessage(sent.id(), adminToken()).as(MessageResponse.class).subject())
            .isEqualTo(request.subject()));
  }

  /**
   * A logged-in user needs no name and email: the token says who the sender is.
   */
  @Test
  @DisplayName("POST /messages returns 200 and links the message to the logged-in user")
  @Description("""
      1. Register a new user and log in.
      2. Build a valid message without name and email.
      3. Send POST /messages with the user's token.
      4. Verify the response status is 200 and the body has the user as user_id, the sent subject
         and text, the status NEW and no name and email.
      5. Verify the user's GET /messages holds the message.
      """)
  void sendMessageAsLoggedInUserTest() {
    TestUser user = registerUser();
    String token = tokenOf(user);
    MessageRequest request = MessageRequestFactory.validWithoutContactData();

    Response response = messages.send(request, token);

    assertThat(response.statusCode()).isEqualTo(200);
    MessageResponse sent = response.as(MessageResponse.class);
    assertAll(
        () -> assertThat(sent.userId()).isEqualTo(user.id()),
        () -> assertThat(sent.subject()).isEqualTo(request.subject()),
        () -> assertThat(sent.message()).isEqualTo(request.message()),
        () -> assertThat(sent.status()).isEqualTo("NEW"),
        () -> assertThat(sent.name()).isNull(),
        () -> assertThat(sent.email()).isNull(),
        () -> assertThat(messages.getMessages(Map.of(), token).as(MessagePage.class).data())
            .extracting(MessageResponse::id).containsExactly(sent.id()));
  }

  /**
   * The longest subject and text the API accepts are stored in full.
   *
   * @param caseName  what is at its limit, shown in the test name
   * @param change    turns a valid request into the boundary case
   * @param extractor reads the value that was stored from the answer
   * @param length    expected length of that value
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("acceptedMessages")
  @DisplayName("POST /messages returns 200 for values at their length limit")
  @Description("""
      1. Take a valid message and set one field to its maximum length (the case under test).
      2. Send POST /messages without a token.
      3. Verify the response status is 200.
      4. Verify the stored value has the full length.
      """)
  void sendMessageAtLengthLimitTest(String caseName, UnaryOperator<MessageRequest> change,
      Function<MessageResponse, String> extractor, int length) {
    MessageRequest request = change.apply(MessageRequestFactory.valid());

    Response response = messages.send(request, null);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(extractor.apply(response.as(MessageResponse.class))).hasSize(length);
  }

  static Stream<Arguments> acceptedMessages() {
    return Stream.of(
        Arguments.of("subject has 120 characters",
            (UnaryOperator<MessageRequest>) r -> r.withSubject(ofLength(MAX_SUBJECT_LENGTH)),
            (Function<MessageResponse, String>) MessageResponse::subject, MAX_SUBJECT_LENGTH),
        Arguments.of("message has 250 characters",
            (UnaryOperator<MessageRequest>) r -> r.withMessage(ofLength(MAX_MESSAGE_LENGTH)),
            (Function<MessageResponse, String>) MessageResponse::message, MAX_MESSAGE_LENGTH));
  }

  /**
   * The validation allows a name of 120 characters, but the stand fails with 500 for a name longer
   * than 60 (the column is shorter than the rule).
   */
  @Test
  @Disabled("BUG: POST /messages with a name of more than 60 characters returns 500 (the rule allows 120)")
  @DisplayName("POST /messages returns 200 for a name of 120 characters")
  @Description("""
      1. Take a valid message and set the name to 120 characters.
      2. Send POST /messages without a token.
      3. Verify the response status is 200 and the stored name has 120 characters.
      """)
  void sendMessageWithLongestNameReturns200Test() {
    MessageRequest request = MessageRequestFactory.valid().withName(ofLength(MAX_NAME_LENGTH));

    Response response = messages.send(request, null);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(MessageResponse.class).name()).hasSize(MAX_NAME_LENGTH);
  }

  /**
   * Invalid message data is rejected with 422, and the error body names exactly the offending
   * field.
   *
   * @param caseName   what is wrong with the request, shown in the test name
   * @param change     turns a valid request into the invalid one
   * @param errorField the only field expected in the error body
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidMessages")
  @DisplayName("POST /messages returns 422 for invalid data")
  @Description("""
      1. Take a valid message and make one field invalid (the case under test).
      2. Send POST /messages without a token.
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key: the invalid field, with at least one message.
      """)
  void sendMessageWithInvalidDataReturns422Test(
      String caseName, UnaryOperator<MessageRequest> change, String errorField) {
    MessageRequest request = change.apply(MessageRequestFactory.valid());

    Response response = messages.send(request, null);

    assertThat(response.statusCode()).isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).containsOnlyKeys(errorField),
        () -> assertThat(response.jsonPath().getList(errorField)).isNotEmpty());
  }

  static Stream<Arguments> invalidMessages() {
    return Stream.of(
        invalid("subject is null", r -> r.withSubject(null), "subject"),
        invalid("subject is empty", r -> r.withSubject(""), "subject"),
        invalid("subject has 121 characters",
            r -> r.withSubject(ofLength(MAX_SUBJECT_LENGTH + 1)), "subject"),
        invalid("subject has a subscript character", r -> r.withSubject("H₂O"), "subject"),
        invalid("message is null", r -> r.withMessage(null), "message"),
        invalid("message is empty", r -> r.withMessage(""), "message"),
        invalid("message has 251 characters",
            r -> r.withMessage(ofLength(MAX_MESSAGE_LENGTH + 1)), "message"),
        invalid("name has 121 characters", r -> r.withName(ofLength(MAX_NAME_LENGTH + 1)), "name"),
        invalid("email is not an email", r -> r.withEmail("not-an-email"), "email"));
  }

  /**
   * Subject and text are both required: a message without them names both fields.
   */
  @Test
  @DisplayName("POST /messages returns 422 naming subject and message when both are missing")
  @Description("""
      1. Take a valid message and set the subject and the text to null.
      2. Send POST /messages without a token.
      3. Verify the response status is 422.
      4. Verify the error body has exactly two keys: 'subject' and 'message'.
      """)
  void sendMessageWithoutSubjectAndTextReturns422Test() {
    MessageRequest request = MessageRequestFactory.valid().withSubject(null).withMessage(null);

    Response response = messages.send(request, null);

    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.jsonPath().getMap("$")).containsOnlyKeys("subject", "message");
  }

  /**
   * An anonymous message without name and email should be a validation error; the stand answers
   * 500 and stores the message anyway.
   */
  @Test
  @Disabled("BUG: POST /messages without name and email and without a token returns 500 (and stores the message)")
  @DisplayName("POST /messages returns 422 for an anonymous message without name and email")
  @Description("""
      1. Build a valid message without name and email.
      2. Send POST /messages without a token.
      3. Verify the response status is 422.
      """)
  void sendAnonymousMessageWithoutContactDataReturns422Test() {
    Response response = messages.send(MessageRequestFactory.validWithoutContactData(), null);

    assertThat(response.statusCode()).isEqualTo(422);
  }

  // ---------------------------------------------------------------- POST /messages/{id}/attach-file

  /**
   * An empty text file is accepted; the endpoint needs no token.
   */
  @Test
  @DisplayName("POST /messages/{id}/attach-file returns 200 for an empty .txt file")
  @Description("""
      1. Register a new user, log in and send a message.
      2. Send POST /messages/{id}/attach-file without a token, with the multipart field 'file':
         an empty file named attachment.txt.
      3. Verify the response status is 200 and the body is {"success": true}.
      """)
  void attachEmptyTextFileTest() {
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(),
        tokenOf(registerUser()));

    Response response = messages.attachFile(sent.id(), "file", "attachment.txt", new byte[0]);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getBoolean("success")).isTrue();
  }

  /**
   * Only empty files with the extension {@code txt} are accepted.
   *
   * @param caseName      what is wrong with the file, shown in the test name
   * @param fileName      file name sent with the part
   * @param content       file content
   * @param expectedError text the first error must contain
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("rejectedFiles")
  @DisplayName("POST /messages/{id}/attach-file returns 400 for a file that is not an empty .txt")
  @Description("""
      1. Register a new user, log in and send a message.
      2. Send POST /messages/{id}/attach-file with a file that is not allowed (the case under
         test).
      3. Verify the response status is 400.
      4. Verify the first of the 'errors' says why the file is refused.
      """)
  void attachRejectedFileReturns400Test(
      String caseName, String fileName, byte[] content, String expectedError) {
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(),
        tokenOf(registerUser()));

    Response response = messages.attachFile(sent.id(), "file", fileName, content);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.jsonPath().getString("errors[0]")).contains(expectedError);
  }

  static Stream<Arguments> rejectedFiles() {
    byte[] empty = new byte[0];
    return Stream.of(
        Arguments.of("text file is not empty", "attachment.txt",
            "content".getBytes(StandardCharsets.UTF_8), "only allow empty files"),
        Arguments.of("empty file is a pdf", "attachment.pdf", empty, "we only accept txt files"),
        Arguments.of("empty file has no extension", "attachment", empty,
            "we only accept txt files"),
        Arguments.of("empty file has a double extension", "attachment.txt.exe", empty,
            "we only accept txt files"));
  }

  /**
   * A request that carries no file is refused.
   */
  @Test
  @DisplayName("POST /messages/{id}/attach-file returns 400 when no file is attached")
  @Description("""
      1. Register a new user, log in and send a message.
      2. Send POST /messages/{id}/attach-file with a multipart body that has no 'file' part.
      3. Verify the response status is 400 and the first error is "No file attached.".
      """)
  void attachWithoutFileReturns400Test() {
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(),
        tokenOf(registerUser()));

    Response response = messages.attachNoFile(sent.id());

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.jsonPath().getString("errors[0]")).isEqualTo("No file attached.");
  }

  /**
   * A file cannot be attached to a message that does not exist; the stand answers 200.
   */
  @Test
  @Disabled("BUG: attach-file for an unknown message id returns 200 instead of 404")
  @DisplayName("POST /messages/{id}/attach-file returns 404 for an unknown message")
  @Description("""
      1. Send POST /messages/<id that does not exist>/attach-file with an empty .txt file.
      2. Verify the response status is 404.
      """)
  void attachToUnknownMessageReturns404Test() {
    Response response = messages.attachFile("no-such-message", "file", "attachment.txt",
        new byte[0]);

    assertThat(response.statusCode()).isEqualTo(404);
  }

  // ---------------------------------------------------------------- POST /messages/{id}/reply

  /**
   * The admin answers a message: the reply is stored and the message goes to IN_PROGRESS.
   */
  @Test
  @DisplayName("POST /messages/{id}/reply returns 201 and adds the reply to the message")
  @Description("""
      1. Register a new user, log in and send a message.
      2. Send POST /messages/{id}/reply with the admin token and a text.
      3. Verify the response status is 201 and the body has the text, an id and a creation time.
      4. Read the message with the user's token and verify it has exactly this reply, written by
         the admin, and that its status is now IN_PROGRESS.
      """)
  void adminReplyIsAddedToMessageTest() {
    String token = tokenOf(registerUser());
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(), token);
    MessageReplyRequest reply = new MessageReplyRequest("Reply written by an API test");

    Response response = messages.reply(sent.id(), reply, adminToken());

    assertThat(response.statusCode()).isEqualTo(201);
    ReplyResponse created = response.as(ReplyResponse.class);
    assertAll(
        () -> assertThat(created.message()).isEqualTo(reply.message()),
        () -> assertThat(created.id()).isNotBlank(),
        () -> assertThat(created.createdAt()).isNotBlank());
    MessageResponse read = messages.getMessage(sent.id(), token).as(MessageResponse.class);
    assertAll(
        () -> assertThat(read.status()).isEqualTo("IN_PROGRESS"),
        () -> assertThat(read.replies()).singleElement().satisfies(found -> {
          assertThat(found.id()).isEqualTo(created.id());
          assertThat(found.message()).isEqualTo(reply.message());
          assertThat(found.user().email()).isEqualTo(Config.adminEmail());
        }));
  }

  /**
   * The longest reply the API accepts is stored.
   */
  @Test
  @DisplayName("POST /messages/{id}/reply returns 201 for a reply of 250 characters")
  @Description("""
      1. Register a new user, log in and send a message.
      2. Send POST /messages/{id}/reply with the admin token and a text of 250 characters.
      3. Verify the response status is 201 and the stored text has 250 characters.
      """)
  void replyAtLengthLimitTest() {
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(),
        tokenOf(registerUser()));

    Response response = messages.reply(sent.id(),
        new MessageReplyRequest(ofLength(MAX_MESSAGE_LENGTH)), adminToken());

    assertThat(response.statusCode()).isEqualTo(201);
    assertThat(response.as(ReplyResponse.class).message()).hasSize(MAX_MESSAGE_LENGTH);
  }

  /**
   * An invalid reply text is rejected with 422 on the field {@code message}.
   *
   * @param caseName what is wrong with the text, shown in the test name
   * @param text     the reply text
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidReplyTexts")
  @DisplayName("POST /messages/{id}/reply returns 422 for an invalid text")
  @Description("""
      1. Register a new user, log in and send a message.
      2. Send POST /messages/{id}/reply with the admin token and an invalid text (the case under
         test).
      3. Verify the response status is 422.
      4. Verify the error body has exactly one key, 'message', with at least one message.
      5. Verify the message has no replies and its status is still NEW.
      """)
  void replyWithInvalidTextReturns422Test(String caseName, String text) {
    String token = tokenOf(registerUser());
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(), token);

    Response response = messages.reply(sent.id(), new MessageReplyRequest(text), adminToken());

    assertThat(response.statusCode()).isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getMap("$")).containsOnlyKeys("message"),
        () -> assertThat(response.jsonPath().getList("message")).isNotEmpty());
    MessageResponse read = messages.getMessage(sent.id(), token).as(MessageResponse.class);
    assertAll(
        () -> assertThat(read.replies()).isEmpty(),
        () -> assertThat(read.status()).isEqualTo("NEW"));
  }

  static Stream<Arguments> invalidReplyTexts() {
    return Stream.of(
        Arguments.of("text is null", null),
        Arguments.of("text is empty", ""),
        Arguments.of("text has 251 characters", ofLength(MAX_MESSAGE_LENGTH + 1)));
  }

  /**
   * A reply needs a token.
   */
  @Test
  @DisplayName("POST /messages/{id}/reply returns 401 without a token")
  @Description("""
      1. Send a message anonymously.
      2. Send POST /messages/{id}/reply without a token.
      3. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void replyWithoutTokenReturns401Test() {
    MessageResponse sent = sendMessage(MessageRequestFactory.valid(), null);

    Response response = messages.reply(sent.id(), new MessageReplyRequest("Reply"), null);

    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized");
  }

  /**
   * A reply to a message of someone else should be refused to an ordinary user; the stand accepts
   * it. (If the bug is still there and this test is enabled, the stranger stays on the stand: a
   * user who wrote a reply cannot be deleted.)
   */
  @Test
  @Disabled("BUG: any logged-in user can reply to any message (expected 403 or 404)")
  @DisplayName("POST /messages/{id}/reply refuses a reply of a user who is not the sender")
  @Description("""
      1. Register two users. The first sends a message.
      2. Send POST /messages/{id}/reply for that message with the token of the second user.
      3. Verify the response status is a client error (4xx).
      """)
  void replyOfAnotherUserIsRefusedTest() {
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(),
        tokenOf(registerUser()));
    String strangerToken = tokenOf(registerUser());

    Response response = messages.reply(sent.id(), new MessageReplyRequest("Reply"), strangerToken);

    assertThat(response.statusCode()).isBetween(400, 499);
  }

  /**
   * A reply to a message that does not exist should be answered with 404; the stand answers 500.
   */
  @Test
  @Disabled("BUG: POST /messages/{unknown id}/reply returns 500 instead of 404")
  @DisplayName("POST /messages/{id}/reply returns 404 for an unknown message")
  @Description("""
      1. Send POST /messages/<id that does not exist>/reply with the admin token.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void replyToUnknownMessageReturns404Test() {
    Response response = messages.reply("no-such-message", new MessageReplyRequest("Reply"),
        adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND);
  }

  // ---------------------------------------------------------------- PUT /messages/{id}/status

  /**
   * The admin moves a message to another status; any status can follow any other.
   *
   * @param caseName what changes, shown in the test name
   * @param from     status the message has before
   * @param to       status the admin sets
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("statusChanges")
  @DisplayName("PUT /messages/{id}/status returns 200 and changes the status")
  @Description("""
      1. Register a new user, log in and send a message (its status is NEW).
      2. If the case starts from another status, set it first with the admin token.
      3. Send PUT /messages/{id}/status with the admin token and the new status (the case under
         test).
      4. Verify the response status is 200 and the body is {"success": true}.
      5. Read the message with the user's token and verify it has the new status.
      """)
  void adminChangesStatusTest(String caseName, String from, String to) {
    String token = tokenOf(registerUser());
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(), token);
    String adminToken = adminToken();
    if (!"NEW".equals(from)) {
      assertThat(messages.updateStatus(sent.id(), new MessageStatusRequest(from), adminToken)
          .statusCode()).as("precondition: set the status " + from).isEqualTo(200);
    }

    Response response = messages.updateStatus(sent.id(), new MessageStatusRequest(to), adminToken);

    assertThat(response.statusCode()).isEqualTo(200);
    assertAll(
        () -> assertThat(response.jsonPath().getBoolean("success")).isTrue(),
        () -> assertThat(messages.getMessage(sent.id(), token).as(MessageResponse.class).status())
            .isEqualTo(to));
  }

  static Stream<Arguments> statusChanges() {
    return Stream.of(
        Arguments.of("NEW to IN_PROGRESS", "NEW", "IN_PROGRESS"),
        Arguments.of("IN_PROGRESS to RESOLVED", "IN_PROGRESS", "RESOLVED"),
        Arguments.of("RESOLVED to NEW", "RESOLVED", "NEW"));
  }

  /**
   * A status outside {@code NEW}, {@code IN_PROGRESS}, {@code RESOLVED} is rejected with 422 and
   * the message keeps its status.
   *
   * @param caseName what is wrong with the value, shown in the test name
   * @param status   the status to send
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidStatuses")
  @DisplayName("PUT /messages/{id}/status returns 422 for an invalid status")
  @Description("""
      1. Register a new user, log in and send a message (its status is NEW).
      2. Send PUT /messages/{id}/status with the admin token and an invalid status (the case
         under test).
      3. Verify the response status is 422.
      4. Verify the 'errors' of the body name the field 'status' with at least one message.
      5. Read the message and verify its status is still NEW.
      """)
  void changeToInvalidStatusReturns422Test(String caseName, String status) {
    String token = tokenOf(registerUser());
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(), token);

    Response response = messages.updateStatus(sent.id(), new MessageStatusRequest(status),
        adminToken());

    assertThat(response.statusCode()).isEqualTo(422);
    assertAll(
        () -> assertThat(response.jsonPath().getList("errors.status")).isNotEmpty(),
        () -> assertThat(messages.getMessage(sent.id(), token).as(MessageResponse.class).status())
            .isEqualTo("NEW"));
  }

  static Stream<Arguments> invalidStatuses() {
    return Stream.of(
        Arguments.of("status is null", null),
        Arguments.of("status is not one of the three", "DONE"),
        Arguments.of("status is in lower case", "resolved"));
  }

  /**
   * A message that does not exist is answered with 404.
   */
  @Test
  @DisplayName("PUT /messages/{id}/status returns 404 for an unknown message")
  @Description("""
      1. Send PUT /messages/<id that does not exist>/status with the admin token and RESOLVED.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void changeStatusOfUnknownMessageReturns404Test() {
    Response response = messages.updateStatus("no-such-message",
        new MessageStatusRequest("RESOLVED"), adminToken());

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo(NOT_FOUND);
  }

  /**
   * Changing the status needs a token.
   */
  @Test
  @DisplayName("PUT /messages/{id}/status returns 401 without a token")
  @Description("""
      1. Send a message anonymously.
      2. Send PUT /messages/{id}/status with RESOLVED and without a token.
      3. Verify the response status is 401 and the message is "Unauthorized".
      4. Read the message with the admin token and verify its status is still NEW.
      """)
  void changeStatusWithoutTokenReturns401Test() {
    MessageResponse sent = sendMessage(MessageRequestFactory.valid(), null);

    Response response = messages.updateStatus(sent.id(), new MessageStatusRequest("RESOLVED"), null);

    assertThat(response.statusCode()).isEqualTo(401);
    assertAll(
        () -> assertThat(response.jsonPath().getString("message")).isEqualTo("Unauthorized"),
        () -> assertThat(
                messages.getMessage(sent.id(), adminToken()).as(MessageResponse.class).status())
            .isEqualTo("NEW"));
  }

  /**
   * Only an admin should change the status; the stand lets every logged-in user do it.
   */
  @Test
  @Disabled("BUG: PUT /messages/{id}/status works for any logged-in user (expected 403 for a non-admin)")
  @DisplayName("PUT /messages/{id}/status returns 403 for a user who is not an admin")
  @Description("""
      1. Register a new user, log in and send a message (its status is NEW).
      2. Send PUT /messages/{id}/status with RESOLVED and the token of that user.
      3. Verify the response status is 403.
      4. Read the message and verify its status is still NEW.
      """)
  void changeStatusAsUserReturns403Test() {
    String token = tokenOf(registerUser());
    MessageResponse sent = sendMessage(MessageRequestFactory.validWithoutContactData(), token);

    Response response = messages.updateStatus(sent.id(), new MessageStatusRequest("RESOLVED"),
        token);

    assertAll(
        () -> assertThat(response.statusCode()).isEqualTo(403),
        () -> assertThat(messages.getMessage(sent.id(), token).as(MessageResponse.class).status())
            .isEqualTo("NEW"));
  }

  // ---------------------------------------------------------------- helpers

  private static Arguments invalid(
      String caseName, UnaryOperator<MessageRequest> change, String errorField) {
    return Arguments.of(caseName, change, errorField);
  }
}
