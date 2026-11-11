package perf;

import static io.gatling.javaapi.core.CoreDsl.constantUsersPerSec;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import config.Config;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import java.time.Duration;

public class DegradationProbeSimulation extends Simulation {

  private static final String PATH = System.getProperty("path", "/products");
  private static final double RPS = Double.parseDouble(System.getProperty("rps", "2"));
  private static final int DURATION_SEC = Integer.getInteger("durationSec", 40);

  private final HttpProtocolBuilder httpProtocol = http
      .baseUrl(Config.apiUrl())
      .acceptHeader("application/json");

  private final ScenarioBuilder probe = scenario("Probe" + PATH)
      .exec(http("GET " + PATH)
      .get(PATH)
      .check(status().is(200)));

  {
    setUp(probe.injectOpen(constantUsersPerSec(RPS).during(Duration.ofSeconds(DURATION_SEC))))
        .protocols(httpProtocol);
  }

}
