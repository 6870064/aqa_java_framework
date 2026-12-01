package metrics;

import com.intuit.karate.RuntimeHook;
import com.intuit.karate.Suite;
import com.intuit.karate.core.Scenario;
import com.intuit.karate.core.ScenarioRuntime;

/**
 * Karate hook that reports every scenario to InfluxDB through {@link InfluxWriter}, with
 * {@code suite=karate}, the feature file as the class and the scenario name as the test.
 *
 * <p>Added next to {@code AllureKarate} in {@code KarateApiTest}. Without it the whole Karate run
 * would be one JUnit test in the dashboards. If Surefire reruns the failed Karate runner, every
 * scenario is reported again as the next attempt, like a rerun JUnit test.
 */
public class InfluxKarateHook implements RuntimeHook {

  @Override
  public void afterScenario(ScenarioRuntime sr) {
    Scenario scenario = sr.scenario;
    String feature = scenario.getFeature().getResource().getRelativePath();
    // a Scenario Outline gives every example the same name: the index tells them apart
    String testId = "karate:" + feature + ":" + scenario.getRefId();
    InfluxWriter.INSTANCE.record(
        testId,
        "karate",
        feature,
        scenario.getName(),
        sr.result.isFailed() ? "failed" : "passed",
        (long) sr.result.getDurationMillis());
  }

  @Override
  public void afterSuite(Suite suite) {
    InfluxWriter.INSTANCE.flush();
  }
}
