package pages;

import config.DriverFactory;
import io.qameta.allure.Step;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Base class for page objects.
 *
 * <p>Takes the current thread's driver from {@link DriverFactory} at construction time, so a page
 * object must be created after the driver is started (after {@code @BeforeEach}). Provides an
 * explicit wait; implicit waits are not used.
 */
public class BasePage {

  /**
   * Maximum time to wait for a condition before failing.
   */
  private static final Duration TIMEOUT = Duration.ofSeconds(10);

  /**
   * Driver of the current thread.
   */
  protected final WebDriver driver = DriverFactory.get();
  /**
   * Explicit wait bound to {@link #driver} with the default timeout.
   */
  protected final WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);


  /**
   * Returns the URL currently open in the browser.
   *
   * @return current URL
   */
  @Step("Read current URL")
  public String getCurrentUrl() {
    return driver.getCurrentUrl();
  }
}
