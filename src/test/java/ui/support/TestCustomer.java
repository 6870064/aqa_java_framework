package ui.support;

/**
 * A customer a test has registered through the API, with the credentials to log in as them in the
 * UI. The password is kept for the login only and is never printed.
 *
 * @param id       id of the user
 * @param email    email of the user
 * @param password password of the user
 */
public record TestCustomer(String id, String email, String password) {

  @Override
  public String toString() {
    return "TestCustomer[email=" + email + "]";
  }
}
