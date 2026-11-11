package ui;

import config.Config;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import pages.AccountPage;
import pages.LoginPage;
import tags.Smoke;

import java.util.stream.Stream;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * UI test for the Toolshop login flow.
 */
class LoginTest extends BaseUITest {

  static Stream<Arguments> rejectedCredentials() {
    return Stream.of(
        Arguments.of("Wrong password for an existing account",
            Config.customerEmail(), "wrong-password-123"),
        Arguments.of("Unknown email", "nobody@example.com", "whatever123"));
  }

  static Stream<Arguments> invalidFormInputs() {
    return Stream.of(
        Arguments.of("Empty email", "", "any-password",
            "Email is required", null),
        Arguments.of("Empty password", Config.customerEmail(), "",
            null, "Password is required"),
        Arguments.of("Both fields empty", "", "",
            "Email is required", "Password is required"),
        Arguments.of("Malformed email", "not-an-email", "any-password",
            "Email format is invalid", null));
  }

  /**
   * A customer with valid credentials logs in and lands on the "My account" page.
   */
  @Test
  @Smoke
  @DisplayName("[UI]. Toolshop. Session lifecycle: Login -> Logout")
  @Description("""
      1. Open the Login page.
      2. Log in as the customer test account (credentials come from Config: -D, env or .env).
      3. Verify the user lands on the 'My account' page: heading text and '/account' URL.
      4. Open the user menu and sign out.
      5. Verify the user is redirected to the Login page and the header shows 'Sign in' again.
      """)
  void customerCanLoginAndLogoutTest() {
    String email = Config.customerEmail();
    String password = Config.customerPassword();

    AccountPage accountPage = new LoginPage()
        .open()
        .loginAs(email, password);

    assertAll(
        () -> assertThat(accountPage.getTitle()).as("account page heading after login")
            .isEqualTo("My account"),
        () -> assertThat(accountPage.getCurrentUrl()).as("URL after login").endsWith("/account"));

    LoginPage loginPage = accountPage.logout();

    assertAll(
        () -> assertThat(loginPage.getCurrentUrl())
            .as("URL after logout")
            .endsWith("/auth/login"),
        () -> assertThat(loginPage.isSignInLinkDisplayed())
            .as("'Sign in' link in the header after logout")
            .isTrue());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("rejectedCredentials")
  @DisplayName("[UI]. Toolshop. Login: wrong credentials are rejected")
  @Description("""
      1. Open the Login page.
      2. Submit the given email and password (see the test data table).
      3. Verify the error 'Invalid email or password' is shown.
      4. Verify the user stays on the Login page ('/auth/login').
      5. Verify no session was created: the header still shows 'Sign in'.
      """)
  void wrongCredentialsAreRejectedTest(String caseName, String email, String password) {
    LoginPage loginPage = new LoginPage()
        .open()
        .submitCredentials(email, password);

    assertAll(
        () -> assertThat(loginPage.getLoginError()).as("login error message")
            .isEqualTo("Invalid email or password"),
        () -> assertThat(loginPage.getCurrentUrl()).as("URL after rejected login")
            .endsWith("/auth/login"),
        () -> assertThat(loginPage.isSignInLinkDisplayed())
            .as("'Sign in' link in the header after rejected login (no session created)")
            .isTrue());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidFormInputs")
  @DisplayName("[UI]. Toolshop. Login: invalid form input shows field validation messages")
  @Description("""
      1. Open the Login page.
      2. Submit the given email and password (see the test data table).
      3. Verify the expected validation message under each invalid field, and no message
         under a valid one.
      4. Verify the user stays on the Login page ('/auth/login').
      """)
  void invalidFormInputShowsValidationMessagesTest(String caseName, String email, String password,
                                               String expectedEmailError, String expectedPasswordError) {
    LoginPage loginPage = new LoginPage().open().submitCredentials(email, password);

    // Present messages first: their waiting guarantees the form has rendered before the
    // no-wait "message is absent" checks below.
    if (expectedEmailError != null) {
      assertThat(loginPage.getEmailError()).as("email validation message")
          .isEqualTo(expectedEmailError);
    }
    if (expectedPasswordError != null) {
      assertThat(loginPage.getPasswordError()).as("password validation message")
          .isEqualTo(expectedPasswordError);
    }
    if (expectedEmailError == null) {
      assertThat(loginPage.hasEmailError()).as("email validation message is shown").isFalse();
    }
    if (expectedPasswordError == null) {
      assertThat(loginPage.hasPasswordError()).as("password validation message is shown")
          .isFalse();
    }
    assertThat(loginPage.getCurrentUrl()).as("URL after submitting invalid form")
        .endsWith("/auth/login");
  }
}
