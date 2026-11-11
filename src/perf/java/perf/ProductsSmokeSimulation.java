package perf;

import config.Config;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import java.time.Duration;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

/**
 * First, read-only simulation: no login, two GET requests per virtual user.
 *
 * <p>1 user at once plus 0.5 new users per second for 20 seconds = about 11 users and 22 requests.
 * That stays under the degradation threshold of {@code GET /products} (50 requests in 60 s), so the
 * run gives the "healthy" baseline of the response times.
 *
 * <p>Run: {@code mvn -Pperf gatling:test -Dgatling.simulationClass=perf.ProductsSmokeSimulation}
 * (clear the API cache of the stand before the run).
 */
public class ProductsSmokeSimulation extends Simulation {

  /** Settings shared by every request: the base URL from {@code .env} (API_URL) and JSON answers. */
  private final HttpProtocolBuilder httpProtocol = http
      .baseUrl(Config.apiUrl())
      .acceptHeader("application/json");

  /**
   * What ONE virtual user does: opens the first catalogue page, remembers the id of the first
   * product in its session and, after a 1 s think time, opens that product.
   */
  private final ScenarioBuilder browse = scenario("Browse products")
      .exec(http("GET /products")
      .get("/products")
      .queryParam("page", "1")
      .check(status().is(200))
          .check(jsonPath("$.data[0].id").saveAs("productId")))
          .pause(Duration.ofSeconds(1))
      .exec(http("GET /products/{id}")
      .get("/products/#{productId}")
      .check(status().is(200)));

  /*
   * Instance initializer: runs when Gatling creates the simulation, after the fields above are
   * initialized. It registers the injection profile (open model: users arrive at a rate, however
   * slow the server is), the protocol and the pass criteria: no failed request and p95 < 500 ms.
   */
  {
    setUp(browse.injectOpen(
        atOnceUsers(1),
        constantUsersPerSec(0.5).during(Duration.ofSeconds(20))))
        .protocols(httpProtocol)
        .assertions(
            global().failedRequests().count().is(0L),
            global().responseTime().percentile(95.0).lt(500));
  }
}