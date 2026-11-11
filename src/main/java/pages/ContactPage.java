package pages;

import enums.Subject;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import pages.model.ContactForm;

import java.io.File;

/**
 * Page object for the Toolshop contact page ({@code /contact}).
 *
 * <p>For a logged-in user the form has no name and email fields (it greets the user by name
 * instead), so {@link #fillMessage} does not touch them; an anonymous user fills them in with
 * {@link #fillAnonymousMessage}.
 */
public class ContactPage extends BasePage {

  /**
   * Heading of the form; its visibility shows the page is loaded.
   */
  private static final By CONTACT_TITLE = By.cssSelector(".auth-form h3");
  /**
   * First name input; for an anonymous user only.
   */
  private static final By FIRST_NAME = By.cssSelector("[data-test='first-name']");

  /**
   * Validation alert under the first name input; shown after a submit with the field empty.
   */
  private static final By FIRST_NAME_ERROR = By.cssSelector("[data-test='first-name-error']");

  /**
   * Last name input; for an anonymous user only.
   */
  private static final By LAST_NAME = By.cssSelector("[data-test='last-name']");

  /**
   * Validation alert under the last name input; shown after a submit with the field empty.
   */
  private static final By LAST_NAME_ERROR = By.cssSelector("[data-test='last-name-error']");

  /**
   * Email input; for an anonymous user only.
   */
  private static final By EMAIL = By.cssSelector("[data-test='email']");

  /**
   * Validation alert under the email input; shown after a submit with the field empty or malformed.
   */
  private static final By EMAIL_ERROR = By.cssSelector("[data-test='email-error']");

  /**
   * Subject dropdown.
   */
  private static final By SUBJECT = By.cssSelector("[data-test='subject']");

  /**
   * Validation alert under the subject dropdown; shown after a submit with no subject selected.
   */
  private static final By SUBJECT_ERROR = By.cssSelector("[data-test='subject-error']");

  /**
   * Message textarea; the form requires at least 50 characters.
   */
  private static final By MESSAGE = By.cssSelector("[data-test='message']");

  /**
   * Validation alert under the message textarea; shown after a submit with the message empty or
   * shorter than 50 characters.
   */
  private static final By MESSAGE_ERROR = By.cssSelector("[data-test='message-error']");

  /**
   * Attachment {@code input[type=file]}; the UI offers only {@code .txt} files in its dialog.
   */
  private static final By ATTACHMENT = By.cssSelector("[data-test='attachment']");

  /**
   * Validation alert under the attachment input; shown after a submit with a file of a wrong type
   * or a non-empty file.
   */
  private static final By ATTACHMENT_ERROR =By.cssSelector("[data-test='attachment-error']");

  /**
   * Send button of the form.
   */
  private static final By SEND = By.cssSelector("[data-test='contact-submit']");
  /**
   * Green alert shown after the message is accepted.
   */
  private static final By SUCCESS_MESSAGE = By.cssSelector(".alert-success");

  /**
   * Waits until the form heading is visible.
   */
  public ContactPage() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(CONTACT_TITLE));
  }

  /**
   * Waits until the subject dropdown is visible and selects its option by the {@code value}
   * attribute.
   *
   * @param subject option value, e.g. {@code customer-service}; see {@link Subject#value()}
   */
  @Step("Select the subject '{subject}'")
  public void selectSubject(String subject) {
    new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(SUBJECT)))
        .selectByValue(subject);
  }

  /**
   * Attaches a file by sending its path straight to the file input.
   *
   * <p>The native file dialog is not opened, so its {@code accept} filter does not apply. The input
   * is not cleared, only waited for to be present. The stand accepts only an empty file.
   *
   * @param file file to attach
   */
  @Step("Attach the file '{file}'")
  public void attachFile(File file) {
    wait.until(ExpectedConditions.presenceOfElementLocated(ATTACHMENT)).sendKeys(file.getPath());
  }

  /**
   * Types the message, selects the subject and attaches the file; does not send the form.
   *
   * <p>Name and email of {@code contactForm} are ignored.
   *
   * @param contactForm subject and message to enter
   * @param file        file to attach
   */
  @Step("Fill in the contact form {contactForm} and attach the file '{file}'")
  public void fillMessage(ContactForm contactForm, File file) {
    selectSubject(contactForm.subject().value());
    fill(MESSAGE, contactForm.message());
    attachFile(file);
  }

  /**
   * Types name, email and message, selects the subject and attaches the file; does not send the
   * form. For an anonymous user, whose name and email fields are empty.
   *
   * @param contactForm name, email, subject and message to enter
   * @param file        file to attach
   */
  @Step("Fill in the contact form {contactForm} as an anonymous user and attach the file '{file}'")
  public void fillAnonymousMessage(ContactForm contactForm, File file) {
    fill(FIRST_NAME, contactForm.firstName());
    fill(LAST_NAME, contactForm.lastName());
    fill(EMAIL, contactForm.email());
    selectSubject(contactForm.subject().value());
    fill(MESSAGE, contactForm.message());
    attachFile(file);
  }

  /**
   * Clicks "Send" and does not wait for any result.
   *
   * <p>For negative scenarios: read the validation alerts afterwards with the {@code get*Error}
   * methods.
   */
  @Step("Click the Send button")
  public void submit() {
    wait.until(ExpectedConditions.elementToBeClickable(SEND)).click();
  }

  /**
   * Clicks "Send" and waits for the confirmation alert.
   *
   * <p>Only for a successful submit: if the form shows validation errors instead, it fails on the
   * wait.
   */
  @Step("Send the message and wait for the confirmation")
  public void send() {
    submit();
    wait.until(ExpectedConditions.visibilityOfElementLocated(SUCCESS_MESSAGE));
  }

  /**
   * Returns the confirmation alert text, waiting until it is visible.
   *
   * @return message text, e.g. {@code Thanks for your message! We will contact you shortly.}
   */
  @Step("Read the confirmation message")
  public String getSuccessMessage() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(SUCCESS_MESSAGE)).getText();
  }

  /**
   * Returns the first name validation error, waiting until it is visible.
   *
   * <p>The alert appears only after a submit; anonymous user only.
   *
   * @return error text
   */
  @Step("Read the first name error")
  public String getFirstNameError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(FIRST_NAME_ERROR)).getText();
  }

  /**
   * Returns the last name validation error, waiting until it is visible.
   *
   * <p>The alert appears only after a submit; anonymous user only.
   *
   * @return error text
   */
  @Step("Read the last name error")
  public String getLastNameError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(LAST_NAME_ERROR)).getText();
  }

  /**
   * Returns the email validation error, waiting until it is visible.
   *
   * <p>The alert appears only after a submit; anonymous user only. It holds the "required" text,
   * the "invalid format" text, or both.
   *
   * @return error text
   */
  @Step("Read the email error")
  public String getEmailError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL_ERROR)).getText();
  }

  /**
   * Returns the subject validation error, waiting until it is visible.
   *
   * <p>The alert appears only after a submit with no subject selected.
   *
   * @return error text
   */
  @Step("Read the subject error")
  public String getSubjectError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(SUBJECT_ERROR)).getText();
  }

  /**
   * Returns the message validation error, waiting until it is visible.
   *
   * <p>The alert appears only after a submit. It holds the "required" text or the "at least 50
   * characters" text.
   *
   * @return error text
   */
  @Step("Read the message error")
  public String getMessageError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(MESSAGE_ERROR)).getText();
  }

  /**
   * Returns the attachment validation error, waiting until it is visible.
   *
   * <p>The alert appears only after a submit with a file of a wrong type or a non-empty file.
   *
   * @return error text
   */
  @Step("Read the attachment error")
  public String getAttachmentError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(ATTACHMENT_ERROR)).getText();
  }
}
