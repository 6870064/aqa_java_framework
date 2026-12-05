package stand;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.mariadb.MariaDBContainer;

import java.time.Duration;

public final class ToolshopStand implements AutoCloseable {
  private static final String DB_IMAGE = "mariadb:10.6";
  private static final String API_IMAGE = "testsmith/practice-software-testing-sprint5-api";
  private static final String DB_ALIAS = "mariadb";
  private static final int API_PORT = 8000;

  private final Network network = Network.newNetwork();

  private final MariaDBContainer db = new MariaDBContainer(DB_IMAGE)
      .withNetwork(network)
      .withNetworkAliases(DB_ALIAS)
      .withDatabaseName("toolshop")
      .withUsername("user")
      .withPassword("root")
      .withUrlParam("sslMode", "disable");

  private final GenericContainer<?> api = new GenericContainer<>(API_IMAGE)
      .withNetwork(network)
      .dependsOn(db)
      .withEnv("PHP_CLI_SERVER_WORKERS", "4")
      .withExposedPorts(API_PORT)
      .withCommand("sh", "-c", String.join(" && ",
          "sed -i 's/^DB_HOST=.*/DB_HOST=" + DB_ALIAS + "/' .env",
          "php artisan config:clear",
          "php artisan migrate:fresh --seed --force",
          "exec php artisan serve --host=0.0.0.0 --port=" + API_PORT))
      .waitingFor(Wait.forHttp("/status").forStatusCode(200)
          .withStartupTimeout(Duration.ofMinutes(3)));

  public ToolshopStand start() {
    api.start();
    return this;
  }

  public String apiUrl() {
    return "http://" + api.getHost() + ":" + api.getMappedPort(API_PORT);
  }

  public String dbUrl() { return db.getJdbcUrl(); }
  public String dbUser() { return db.getUsername(); }
  public String dbPassword() { return db.getPassword(); }

  @Override
  public void close() {
    api.stop();
    db.stop();
    network.close();
  }
}