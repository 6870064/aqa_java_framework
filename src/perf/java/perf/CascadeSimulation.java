package perf;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import api.model.requests.LoginRequest;
import config.Config;
import io.gatling.javaapi.core.FeederBuilder;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import org.jspecify.annotations.NonNull;

import java.time.Duration;

public class CascadeSimulation extends Simulation {

  private static final double VICTIM_RPS = Double.parseDouble(System.getProperty("victimRps", "1"));
  private static final double LOGIN_START = Double.parseDouble(System.getProperty("loginStart", "1"));
  private static final double LOGIN_STEP = Double.parseDouble(System.getProperty("loginStep", "1"));
  private static final int STEPS = Integer.getInteger("steps", 4);
  private static final int STEP_SEC = Integer.getInteger("stepSec", 30);
  private static final int BASELINE_SEC = Integer.getInteger("baselineSec", 30);
  /** The victim keeps running after the storm, to show the recovery. */
  private static final int RECOVERY_SEC = Integer.getInteger("recoverySec", 30);
  private static final String PASSWORD = Config.perfUserPassword();

  private final HttpProtocolBuilder httpProtocol = http
      .baseUrl(Config.apiUrl())
      .acceptHeader("application/json")
      .contentTypeHeader("application/json");

  private final FeederBuilder<String> users = csv("users.csv").circular();

  private final ScenarioBuilder victim = scenario("Victim")
      .exec(http("POST /carts")
      .post("/carts")
      .check(status().is(201)));

  private final ScenarioBuilder loginStorm = scenario("Login storm")
      .feed(users)
      .exec(http("POST /users/login")
          .post("/users/login")
          .body(StringBody(session ->
              PerfJson.toJson(new LoginRequest(session.getString("email"), PASSWORD))))
          .check(status().is(200)));
  {

  int totalSec = BASELINE_SEC + STEPS * STEP_SEC + RECOVERY_SEC;
  setUp(
      victim.injectOpen(
          constantUsersPerSec(VICTIM_RPS).during(Duration.ofSeconds(totalSec))),
      loginStorm.injectOpen(
  nothingFor(Duration.ofSeconds(BASELINE_SEC)),
  incrementUsersPerSec(LOGIN_STEP)
                .times(STEPS)
                .eachLevelLasting(Duration.ofSeconds(STEP_SEC))
      .startingFrom(LOGIN_START)))
      .protocols(httpProtocol);
}


}
