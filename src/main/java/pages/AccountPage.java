package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Page object for the "My account" page ({@code /account}) that opens after a successful login.
 */
public class AccountPage extends BasePage {

  /**
   * Page heading; absent on the login page, so its appearance confirms the login succeeded.
   */
  private static final By TITLE = By.cssSelector("[data-test='page-title']");

  /**
   * User menu in the header ("Jane Doe"); opens the dropdown with account links.
   */
  private static final By NAV_MENU = By.cssSelector("[data-test='nav-menu']");
  /**
   * "Sign out" item of the user dropdown; visible only after the menu is opened.
   */
  private static final By SIGN_OUT = By.cssSelector("[data-test='nav-sign-out']");

  private static final By HOME = By.cssSelector("[data-test='nav-home']");

  private static final By FILTERS_TITLE = By.cssSelector("#filters h4.grid-title");

  /**
   * Returns the page heading text, waiting until the heading is visible.
   *
   * @return heading text, e.g. {@code My account}
   */
  @Step("Read account page title")
  public String getTitle() {
    return
        wait.until(ExpectedConditions.visibilityOfElementLocated(TITLE)).getText();
  }

  /**
   * Opens the user menu, signs out and waits for the redirect to the login page.
   *
   * @return the login page shown after sign-out
   */
  @Step("Log out via the user menu")
  public LoginPage logout() {
    wait.until(ExpectedConditions.elementToBeClickable(NAV_MENU)).click();
    wait.until(ExpectedConditions.elementToBeClickable(SIGN_OUT)).click();
    wait.until(ExpectedConditions.urlContains("/auth/login"));
    return new LoginPage();
  }

  @Step("Go to the home page")
  public HomePage goToHomePage() {
    wait.until(ExpectedConditions.elementToBeClickable(HOME)).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(FILTERS_TITLE));
    return new HomePage();
  }
}
