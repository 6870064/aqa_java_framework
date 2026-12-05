package karate;

import com.intuit.karate.Results;
import com.intuit.karate.Runner;
import io.qameta.allure.karate.AllureKarate;
import metrics.InfluxKarateHook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tags.Regression;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JUnit 5 entry point for the Karate DSL API tests: runs every {@code .feature} file under
 * {@code src/test/resources/karate} against the API from {@link config.Config#apiUrl()}, which
 * {@code karate-config.js} reads, so both API suites point at the same stand.
 *
 * <p>The features are a fast, readable regression and contract layer next to the REST Assured
 * suite: each scenario checks the status, the seeded data and the shape of the body against a
 * JSON schema in {@code karate/schemas}.
 *
 * <p>{@link AllureKarate} writes every scenario, its steps and HTTP calls to
 * {@code target/allure-results}, so they appear in the same Allure report as the REST Assured
 * tests. Karate's own HTML report is in {@code target/karate-reports}.
 *
 * <p>{@link InfluxKarateHook} sends every scenario to InfluxDB for the Grafana dashboards when
 * {@code INFLUX_URL} is set.
 *
 * <p>Tags: {@code api} and {@code regression} like the other API tests, plus {@code karate} to run
 * only these ({@code mvn test -Dgroups=karate}). One feature or Karate tag is chosen with
 * {@code -Dkarate.options="classpath:karate/brands.feature"} or
 * {@code -Dkarate.options="--tags @smoke"}.
 */
@Tag("api")
@Tag("karate")
@Regression
public class KarateApiTest {


  /**
   * Runs all features in one thread and fails if any scenario failed.
   *
   * <p>One thread on purpose: with several threads the {@link AllureKarate} hook left the run
   * hanging. The failed scenarios and their errors are put into the assertion message.
   */
  @Test
  @DisplayName(("Karate API features pass"))
  void karateFeaturePassTest() {
    Runner.Builder<?> runner = Runner.path("classpath:karate");
    // scenarios tagged @known-bug fail because of a bug in Toolshop: skipped unless -DknownBugs=true
    if (!Boolean.getBoolean("knownBugs")) {
      runner.tags("~@known-bug");
    }
    Results results = runner
        .hook(new AllureKarate())
        .hook(new InfluxKarateHook())
        .outputCucumberJson(false)
        .parallel(1);

    assertThat(results.getFailCount())
        .as("failed Karate scenario:%n%s", results.getErrorMessages())
        .isZero();
  }
}
