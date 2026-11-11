package pages.model;

import enums.Subject;

/**
 * Data entered into the contact form.
 *
 * <p>The form has two modes. An anonymous visitor fills in the name and the email. For a logged-in
 * user those fields are not on the form at all (it greets the user by name instead), so only the
 * subject and the message are filled in.
 *
 * @param firstName first name; {@code null} when the user is logged in and the form has no such
 *                  field
 * @param lastName  last name; {@code null} when the user is logged in and the form has no such
 *                  field
 * @param email     email address; {@code null} when the user is logged in and the form has no such
 *                  field
 * @param subject   subject of the message
 * @param message   text of the message, at least 50 characters
 */
public record ContactForm(
    String firstName,
    String lastName,
    String email,
    Subject subject,
    String message) {
}
