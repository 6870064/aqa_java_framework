package stand;

import config.Config;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;
import stand.ToolshopStand;

/**
 * Points a whole test run at a {@link ToolshopStand} in Docker instead of the docker compose stand.
 *
 * <p>Active only with {@code -Dtestcontainers=true} (or env {@code TESTCONTAINERS=true}); otherwise it
 * does nothing and the tests use the URLs from {@code .env} as before. Registered through
 * {@code META-INF/services/org.junit.platform.launcher.LauncherSessionListener}, so the tests need no
 * annotation and no base class.
 *
 * <p>A launcher session opens before JUnit discovers the tests, so the stand is up and the system
 * properties {@code apiUrl}, {@code dbUrl}, {@code dbUser} and {@code dbPassword} are set before any
 * test class (and the static {@code BaseApiTest.SPEC}) reads {@link Config}. System properties win over
 * env and {@code .env} there. Global properties are safe here because the whole run targets the
 * containers; the stand starts once per run, not per class.
 */
public class TestcontainersStandListener implements LauncherSessionListener {
  /** The running stand, or {@code null} when the listener is off. */
  private ToolshopStand stand;

  /**
   * Starts the stand and redirects the API and DB settings to it, if enabled.
   *
   * @param session the launcher session that is opening
   */
  @Override
  public void launcherSessionOpened(LauncherSession session) {
    if (!Config.testcontainers()) {
      return;
    }
    stand = new ToolshopStand().start();
    System.setProperty("apiUrl", stand.apiUrl());
    System.setProperty("dbUrl", stand.dbUrl());
    System.setProperty("dbUser", stand.dbUser());
    System.setProperty("dbPassword", stand.dbPassword());
  }

  /**
   * Stops the stand after the last test, if it was started.
   *
   * @param session the launcher session that is closing
   */
  @Override
  public void launcherSessionClosed(LauncherSession session) {
    if (stand != null) {
      stand.close();
    }
  }
}