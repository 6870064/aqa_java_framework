package ui.support;

import config.Config;
import config.DriverFactory;
import io.qameta.allure.Allure;
import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

public class AllureFailureExtension implements AfterTestExecutionCallback, AfterEachCallback {

  private static final Logger LOG = LoggerFactory.getLogger(AllureFailureExtension.class);
  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(AllureFailureExtension.class);
  private static final String SESSION_ID = "sessionId";

  // runs right after the test method, BEFORE @AfterEach: the browser is still open
  @Override
  public void afterTestExecution(ExtensionContext context) {
    if (context.getExecutionException().isEmpty()) {
      return;
    }
    try {
      WebDriver driver = DriverFactory.get();
      byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
      Allure.addAttachment("Screenshot on failure", "image/png",
          new ByteArrayInputStream(png), ".png");
      Allure.addAttachment("Page source", "text/html", driver.getPageSource(), ".html");
      if (driver instanceof RemoteWebDriver remote) {
        context.getStore(NAMESPACE).put(SESSION_ID, remote.getSessionId().toString());
      }
    } catch (RuntimeException e) {
      // an attachment problem must not hide the real failure of the test
      LOG.warn("Cannot attach the screenshot of the failed test", e);
    }
  }

  // runs AFTER @AfterEach: the session is closed, the recorder has finished the file
  @Override
  public void afterEach(ExtensionContext context) {
    String sessionId = context.getStore(NAMESPACE).remove(SESSION_ID, String.class);
    String videoDir = Config.videoDir();
    if (sessionId == null || videoDir == null) {
      return;
    }
    try {
      Path video = waitForVideo(Path.of(videoDir), sessionId);
      try (InputStream in = Files.newInputStream(video)) {
        Allure.addAttachment("Video", "video/mp4", in, ".mp4");
      }
    } catch (ConditionTimeoutException | IOException | UncheckedIOException e) {
      LOG.warn("Cannot attach the video of session {}", sessionId, e);
    }
  }

  // waits until the file exists and its size stops growing (no Thread.sleep)
  private static Path waitForVideo(Path dir, String sessionId) {
    AtomicLong lastSize = new AtomicLong(-1);
    return Awaitility.await("video of session " + sessionId)
        .atMost(Duration.ofSeconds(30))
        .pollInterval(Duration.ofSeconds(1))
        .until(() -> findVideo(dir, sessionId),
            found -> found.filter(file -> sizeIsStable(file, lastSize)).isPresent())
        .orElseThrow();
  }

  private static Optional<Path> findVideo(Path dir, String sessionId) throws IOException {
    if (!Files.isDirectory(dir)) {
      return Optional.empty();
    }
    try (Stream<Path> files = Files.walk(dir)) {
      return files
          .filter(file -> file.getFileName().toString().contains(sessionId))
          .filter(file -> file.getFileName().toString().endsWith(".mp4"))
          .findFirst();
    }
  }

  private static boolean sizeIsStable(Path file, AtomicLong lastSize) {
    try {
      long size = Files.size(file);
      return size > 0 && size == lastSize.getAndSet(size);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}