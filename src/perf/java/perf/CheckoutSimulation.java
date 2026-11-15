package perf;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import api.model.requests.CartItemRequest;
import api.model.requests.InvoiceRequest;
import api.model.requests.LoginRequest;
import config.Config;
import io.gatling.javaapi.core.FeederBuilder;
import io.gatling.javaapi.core.PopulationBuilder;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import java.time.Duration;
import java.util.List;

public class CheckoutSimulation extends Simulation {

  private static final String PROFILE = System.getProperty("profile", "smoke");
  private static final String PASSWORD = Config.perfUserPassword();
  private static final int P95_MS = Integer.getInteger("p95Ms", 800);
  private static final double MAX_ERROR_PCT =
      Double.parseDouble(System.getProperty("maxErrorPct", "1.0"));
  private static final int SPIKE_USERS = Integer.getInteger("spikeUsers", 100);
  private static final int SPIKE_SEC = Integer.getInteger("spikeSec", 10);

  private final HttpProtocolBuilder httpProtocol = http
      .baseUrl(Config.apiUrl())
      .acceptHeader("application/json")
      .contentTypeHeader("application/json");

  private final FeederBuilder<String> users = csv("users.csv").circular();

  private final ScenarioBuilder checkout = scenario("Login, browse, cart, checkout")
      .feed(users)
      .exec(http("POST /users/login")
          .post("/users/login")
          .body(StringBody(session ->
              PerfJson.toJson(new LoginRequest(session.getString("email"), PASSWORD))))
          .check(status().is(200))
          .check(jsonPath("$.access_token").saveAs("token")))
      .exitHereIfFailed()
      .pause(Duration.ofSeconds(1), Duration.ofSeconds(3))
      .exec(http("GET /products")
          .get("/products")
          .queryParam("page", "1")
          .check(status().is(200))
          .check(jsonPath("$.data[?(@.in_stock == true)].id").findRandom().saveAs("productId")))
      .exitHereIfFailed()
      .pause(Duration.ofSeconds(1), Duration.ofSeconds(3))
      .exec(http("POST /carts")
          .post("/carts")
          .check(status().is(201))
          .check(jsonPath("$.id").saveAs("cartId")))
      .exitHereIfFailed()
      .exec(http("POST /carts/{id}")
          .post("/carts/#{cartId}")
          .body(StringBody(session ->
              PerfJson.toJson(new CartItemRequest(session.getString("productId"), 1))))
          .check(status().is(200)))
      .exitHereIfFailed()
      .pause(Duration.ofSeconds(1), Duration.ofSeconds(3))
      .exec(http("POST /invoices")
          .post("/invoices")
          .header("Authorization", "Bearer #{token}")
          .body(StringBody(session -> PerfJson.toJson(invoice(session.getString("cartId")))))
          .check(status().is(201))
          .check(jsonPath("$.invoice_number").exists()));

  {
    setUp(population(checkout, PROFILE))
        .protocols(httpProtocol)
        .assertions(
            global().failedRequests().percent().lte(MAX_ERROR_PCT),
            forAll().responseTime().percentile(95.0).lt(P95_MS));
  }

  private static PopulationBuilder population(ScenarioBuilder scenario, String profile) {
    return switch (profile) {
      case "smoke" -> scenario.injectOpen(atOnceUsers(1));
      case "load" -> scenario.injectOpen(
          rampUsersPerSec(0.05).to(0.3).during(Duration.ofSeconds(60)),
          constantUsersPerSec(0.3).during(Duration.ofSeconds(120)));
      case "stress" -> scenario.injectOpen(
          incrementUsersPerSec(0.2)
              .times(5)
              .eachLevelLasting(Duration.ofSeconds(30))
              .separatedByRampsLasting(Duration.ofSeconds(10))
              .startingFrom(0.2));
      case "spike" -> scenario.injectOpen(
          constantUsersPerSec(0.2).during(Duration.ofSeconds(30)),
          stressPeakUsers(SPIKE_USERS).during(Duration.ofSeconds(SPIKE_SEC)),
          constantUsersPerSec(0.2).during(Duration.ofSeconds(90)));
      default -> throw new IllegalArgumentException(
          "Unknown profile '" + profile + "', use smoke, load or stress");
    };
  }

  private static InvoiceRequest invoice(String cartId) {
    return new InvoiceRequest(
        "cash-on-delivery", List.of(),
        "Perf street 1", "Vienna", null, "Austria", "1010",
        cartId, null, null, null);
  }
}