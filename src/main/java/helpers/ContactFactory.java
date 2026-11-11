package helpers;

import config.Config;
import enums.Subject;
import io.qameta.allure.Step;
import pages.model.ContactForm;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Creates valid {@link ContactForm}s for the Toolshop contact page. The subject and the message
 * are random, so every call gives a new form.
 */
public class ContactFactory {

  public ContactFactory() {
  }

  /** Characters a random message is made of. */
  private static final String ALPHABET =
      "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

  /** Shortest message the form accepts ("Message must be minimal 50 characters"). */
  private static final int MIN_MESSAGE_LENGTH = 50;
  /** Upper bound of a random message; the form has no limit, it only keeps the text short. */
  private static final int MAX_MESSAGE_LENGTH = 200;

  /**
   * Builds a valid form for an anonymous user: a fixed name, the customer's email and a random
   * subject and message.
   *
   * @return a form with every field filled in
   */
  @Step("Build a valid contact form for a user")
  public static ContactForm createValidContactForUser() {
    return new ContactForm("John", "Doe", Config.customerEmail(), randomSubject(), randomMessage());
  }

    
  /**
   * Builds a valid form for a logged-in user: the page prefills name and email from the account,
   * so they are {@code null} here.
   *
   * @return a form with a random subject and message
   */
  @Step("Build a valid contact form for a logged-in user")
  public static ContactForm createValidContactForUserLoggedIn() {

    return new ContactForm(null, null, null, randomSubject(), randomMessage());
  }

  /**
   * Generates a message of random length from {@link #ALPHABET}.
   *
   * <p>Uses {@link ThreadLocalRandom}, so it is safe to call from parallel tests.
   *
   * @return a string of 50 to 200 characters, never shorter than the form's minimum
   */
  public static String randomMessage() {
    Random random = ThreadLocalRandom.current();
    int length = random.nextInt(MIN_MESSAGE_LENGTH, MAX_MESSAGE_LENGTH + 1);
    StringBuilder message = new StringBuilder(length);
    for (int i = 0; i < length; i++) {
      message.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return message.toString();
  }

  /**
   * Picks one of the subjects of the dropdown at random.
   *
   * @return a random {@link Subject}
   */
  public static Subject randomSubject() {
    Subject[] subjects = Subject.values();
    return subjects[ThreadLocalRandom.current().nextInt(subjects.length)];
  }

}
