package stand;

import config.Config;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;
import stand.ToolshopStand;

public class TestcontainersStandListener implements LauncherSessionListener {
  private ToolshopStand stand;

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

  @Override
  public void launcherSessionClosed(LauncherSession session) {
    if (stand != null) {
      stand.close();
    }
  }
}