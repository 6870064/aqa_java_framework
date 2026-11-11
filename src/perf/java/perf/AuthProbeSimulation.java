package perf;

import static io.gatling.javaapi.core.CoreDsl.constantUsersPerSec;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import api.model.requests.LoginRequest;
import api.model.responses.LoginResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import config.Config;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class AuthProbeSimulation extends Simulation {

  private static final String PATH_TEMPLATE = System.getProperty("path", "/invoices/{invoiceId}");
  private static final String AS = System.getProperty("as", "customer");
  private static final double RPS = Double.parseDouble(System.getProperty("rps", "2"));
  private static final int DURATION_SEC = Integer.getInteger("durationSec", 40);

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final HttpClient CLIENT = HttpClient.newHttpClient();

  private final String token = login();
  private final String path = resolvePath();

  private final HttpProtocolBuilder httpProtocol = http
      .baseUrl(Config.apiUrl())
      .acceptHeader("application/json")
      .authorizationHeader("Bearer " + token);

  private final ScenarioBuilder probe = scenario("Probe " + PATH_TEMPLATE)
      .exec(http("GET " + PATH_TEMPLATE)
          .get(path)
          .check(status().is(200)));

  {
    setUp(probe.injectOpen(constantUsersPerSec(RPS).during(Duration.ofSeconds(DURATION_SEC))))
        .protocols(httpProtocol);
  }

  private static String login() {
    LoginRequest credentials = "admin".equals(AS)
        ? new LoginRequest(Config.adminEmail(), Config.adminPassword())
        : new LoginRequest("customer@practicesoftwaretesting.com", Config.perfUserPassword());
    HttpRequest request = HttpRequest.newBuilder(URI.create(Config.apiUrl() + "/users/login"))
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(PerfJson.toJson(credentials)))
        .build();
    String body = send(request, 200);
    try {
      return MAPPER.readValue(body, LoginResponse.class).accessToken();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private String resolvePath() {
    if (!PATH_TEMPLATE.contains("{invoiceId}")) {
      return PATH_TEMPLATE;
    }
    HttpRequest request = HttpRequest.newBuilder(URI.create(Config.apiUrl() + "/invoices"))
        .header("Accept", "application/json")
        .header("Authorization", "Bearer " + token)
        .GET()
        .build();
    try {
      JsonNode page = MAPPER.readTree(send(request, 200));
      String invoiceId = page.path("data").path(0).path("id").asText();
      if (invoiceId.isEmpty()) {
        throw new IllegalStateException("The user has no invoices: run CheckoutSimulation first");
      }
      return PATH_TEMPLATE.replace("{invoiceId}", invoiceId);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static String send(HttpRequest request, int expectedStatus) {
    try {
      HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != expectedStatus) {
        throw new IllegalStateException(request.method() + " " + request.uri() + " answered "
            + response.statusCode() + ": " + response.body());
      }
      return response.body();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }
}