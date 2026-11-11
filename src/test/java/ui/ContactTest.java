package ui;

import config.Config;
import helpers.ContactFactory;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pages.AccountPage;
import pages.ContactPage;
import pages.LoginPage;
import pages.model.ContactForm;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * UI tests of the contact page: a logged-in and an anonymous user send a message, and the form
 * shows validation errors. Relies on the browser set up in {@link BaseUITest}.
 */
class ContactTest extends BaseUITest {

  @Test
  @DisplayName("[UI]. Toolshop. Contact: a logged-in user sends a message with an empty attachment")
  @Description("""
      1. Prepare an empty .txt file and a valid contact form with a random subject and message
         (precondition). The form has no name and email fields for a logged-in user.
      2. Log in as the customer and open the 'Contact' page from the header.
      3. Select the subject, fill in the message, attach the empty file and send the form.
      4. Verify the page shows the confirmation message.
      """)
  void loggedInUserSendsMessageWithEmptyAttachmentTest(@TempDir Path tempDir) throws IOException {
    File emptyFile = Files.createFile(tempDir.resolve("empty.txt")).toFile();
    ContactForm contactForm = ContactFactory.createValidContactForUserLoggedIn();

    String email = Config.customerEmail();
    String password = Config.customerPassword();

    AccountPage accountPage = new LoginPage()
        .open()
        .loginAs(email, password);
    ContactPage contactPage = accountPage.header().openContact();
    contactPage.fillMessage(contactForm, emptyFile);
    contactPage.send();

    assertThat(contactPage.getSuccessMessage())
        .as("confirmation message shown after the contact form is sent")
        .isEqualTo("Thanks for your message! We will contact you shortly.");
  }

  @Test
  @DisplayName("[UI]. Toolshop. Contact: an anonymous user sends a message"
      + " with an empty attachment")
  @Description("""
      1. Prepare an empty .txt file and a valid contact form with a name, an email, a random
         subject and a random message (precondition).
      2. Without logging in, open the 'Contact' page from the header.
      3. Fill in the name, the email, the subject and the message, attach the empty file and send
         the form.
      4. Verify the page shows the confirmation message.
      """)
  void userSendsMessageWithEmptyAttachmentTest(@TempDir Path tempDir) throws IOException {
    File emptyFile = Files.createFile(tempDir.resolve("empty.txt")).toFile();
    ContactForm contactForm = ContactFactory.createValidContactForUser();

    LoginPage loginPage = new LoginPage().open();

    ContactPage contactPage = loginPage.header().openContact();
    contactPage.fillAnonymousMessage(contactForm, emptyFile);
    contactPage.send();

    assertThat(contactPage.getSuccessMessage())
        .as("confirmation message shown after the contact form is sent")
        .isEqualTo("Thanks for your message! We will contact you shortly.");
  }

  @Test
  @DisplayName("[UI]. Toolshop. Contact: an anonymous user sees validation errors"
      + " when sending an empty form with a non-empty attachment")
  @Description("""
      1. Prepare a non-empty .txt file.
      2. Without logging in, open the 'Contact' page from the header.
      3. Attach the file, leave all other fields empty and click 'Send'.
      4. Verify each field shows its error: 'First name is required', 'Last name is required',
         'Email is required', 'Subject is required', 'Message is required' and, for the
         attachment, 'File should be empty.'.
      """)
  void attemptToSendMessageWithoutRequiredFieldsTest(@TempDir Path tempDir) throws IOException {
    File notEmpty = Files.writeString(tempDir.resolve("not-empty.txt"), "some text").toFile();
    LoginPage accountPage = new LoginPage().open();

    ContactPage contactPage = accountPage.header().openContact();
    contactPage.attachFile(notEmpty);
    contactPage.submit();
    assertAll(
        "validation errors of the empty contact form",
        () -> assertThat(contactPage.getFirstNameError())
            .as("validation error under the first name field")
            .isEqualTo("First name is required"),
        () -> assertThat(contactPage.getLastNameError())
            .as("validation error under the last name field")
            .isEqualTo("Last name is required"),
        () -> assertThat(contactPage.getEmailError())
            .as("validation error under the email field")
            .isEqualTo("Email is required"),
        () -> assertThat(contactPage.getSubjectError())
            .as("validation error under the subject dropdown")
            .isEqualTo("Subject is required"),
        () -> assertThat(contactPage.getMessageError())
            .as("validation error under the message field")
            .isEqualTo("Message is required"),
        () -> assertThat(contactPage.getAttachmentError())
            .as("validation error under the attachment field")
            .isEqualTo("File should be empty."));
  }
}