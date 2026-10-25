package ui;

import config.DriverFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import tags.Regression;

/**
 * Base class for UI tests: starts a browser before each test and closes it afterwards.
 *
 * <p>Page objects used in a test must be created inside the test method, after {@link #setUp()}.
 *
 * <p>The {@code ui} tag is inherited by every subclass, so CI selects all UI tests with
 * {@code -Dgroups=ui}.
 */
@Tag("ui")
@Regression
public abstract class BaseUITest {

  /**
   * Starts a browser for the current thread before every test.
   */
  @BeforeEach
  void setUp() {
    DriverFactory.create();
  }

  /**
   * Closes the browser after every test, also when the test failed.
   */
  @AfterEach
  void tearDown() {
    DriverFactory.quit();
  }

}
