package perf;

import static io.gatling.javaapi.core.CoreDsl.StringBody;
import static io.gatling.javaapi.core.CoreDsl.constantUsersPerSec;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import config.Config;
import helpers.UserRequestFactory;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import java.time.Duration;

public class RegisterProbeSimulation extends Simulation {

  private static final double RPS = Double.parseDouble(System.getProperty("rps", "1"));
  private static final int DURATION_SEC = Integer.getInteger("durationSec", 50);

  private final HttpProtocolBuilder httpProtocol = http
      .baseUrl(Config.apiUrl())
      .acceptHeader("application/json")
      .contentTypeHeader("application/json");

  private final ScenarioBuilder probe = scenario("Probe POST /users/register")
      .exec(http("POST /users/register")
          .post("/users/register")
          .body(StringBody(session -> PerfJson.toJson(UserRequestFactory.valid())))
          .check(status().is(201)));

  {
    setUp(probe.injectOpen(constantUsersPerSec(RPS).during(Duration.ofSeconds(DURATION_SEC))))
        .protocols(httpProtocol);
  }
}