package config;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.LocalFileDetector;
import org.openqa.selenium.remote.RemoteWebDriver;

/**
 * Creates, stores and closes the {@link WebDriver} used by tests.
 *
 * <p>The driver is kept in a {@link ThreadLocal}, so every thread owns its own browser. This makes
 * parallel test execution safe: tests running in different threads never share a session.
 *
 * <p>Typical lifecycle: {@link #create()} before a test, {@link #get()} from page objects,
 * {@link #quit()} after the test.
 */
public final class DriverFactory {

  /**
   * Per-thread holder of the driver; each thread sees only its own value.
   */
  private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

  private DriverFactory() {
  }

  /**
   * Starts a Chrome browser for the current thread and stores it.
   *
   * <p>Headless mode, container mode and window size come from {@link Config}. In container mode
   * Chrome gets {@code --no-sandbox} (it cannot start its sandbox as root) and
   * {@code --disable-dev-shm-usage} (the default {@code /dev/shm} of a container is too small).
   * The driver binary is resolved automatically by Selenium Manager.
   *
   * <p>When {@link Config#remoteUrl()} is set, the browser starts on that remote Selenium with
   * video recording ({@code se:recordVideo}) and never headless, because the recorder films the
   * screen of the container.
   *
   * @throws IllegalStateException if the current thread already has a driver, which would
   *                               otherwise leak the previous browser
   */
  public static void create() {
    if (DRIVER.get() != null) {
      throw new IllegalStateException(
          "Driver is already initialized for thread " +
              Thread.currentThread().getName());
    }

    ChromeOptions options = new ChromeOptions();
    String remoteUrl = Config.remoteUrl();
    // headless gives a black video: the recorder films the container's screen
    if (Config.headless() && remoteUrl == null) {
      options.addArguments("--headless=new");
    }
    if (Config.containerMode()) {
      options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
    }
    options.addArguments("--window-size=" + Config.windowWidth() + "," + Config.windowHeight());
    if (remoteUrl == null) {
      DRIVER.set(new ChromeDriver(options));
    } else {
      options.setCapability("se:recordVideo", true);
      WebDriver driver = RemoteWebDriver.builder()
          .oneOf(options)
          .address(remoteUrl)
          .build();
      // the browser runs in another container: sendKeys of a local file path uploads the file to it first,
      // otherwise Chrome looks for the path on its own file system ("File not found")
      ((RemoteWebDriver) driver).setFileDetector(new LocalFileDetector());
      DRIVER.set(driver);
    }
  }

  /**
   * Returns the driver that belongs to the current thread.
   *
   * @return the current thread's driver
   * @throws IllegalStateException if {@link #create()} was not called in this thread
   */
  public static WebDriver get() {
    WebDriver driver = DRIVER.get();
    if (driver == null) {
      throw new IllegalStateException(
          "Driver is not initialized for thread " +
              Thread.currentThread().getName());
    }
    return driver;
  }

  /**
   * Closes the browser of the current thread and clears the thread-local slot.
   *
   * <p>Safe to call when no driver exists. The slot is cleared in {@code finally}, so a failing
   * {@code quit()} never leaves a dead driver behind in a pooled thread.
   */
  public static void quit() {
    WebDriver driver = DRIVER.get();
    try {
      if (driver != null) {
        driver.quit();
      }
    } finally {
      DRIVER.remove();
    }
  }
}
