package stand;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.mariadb.MariaDBContainer;

import java.time.Duration;

/**
 * Throwaway Toolshop backend in Docker for one test run: MariaDB 10.6 and the Laravel API of sprint5,
 * started with Testcontainers on a private network.
 *
 * <p>The database starts empty; the API container creates the schema and the seed data itself
 * ({@code php artisan migrate:fresh --seed}), so the data is the same as on the docker compose stand and
 * no SQL dump has to be kept in the repository. The API is served by {@code php artisan serve}: the image
 * runs php-fpm only, and the nginx image of Toolshop on Docker Hub is arm64-only. The UI is not started:
 * only API and DB tests use this stand, the full environment is the job of the compose stand (and of Helm
 * later).
 *
 * <p>Both containers get random host ports, so several runs (or a running compose stand) do not clash.
 * Ryuk of Testcontainers removes them even if the JVM is killed.
 *
 * @see TestcontainersStandListener
 */
public final class ToolshopStand implements AutoCloseable {
  /** Same engine and major version as the MariaDB of the compose stand. */
  private static final String DB_IMAGE = "mariadb:10.6";
  /** amd64-only image: on Apple Silicon Docker Desktop runs it under Rosetta. */
  private static final String API_IMAGE = "testsmith/practice-software-testing-sprint5-api";
  /** Host name of the database inside the network, used by the API container. */
  private static final String DB_ALIAS = "mariadb";
  /** Port of {@code php artisan serve} inside the API container. */
  private static final int API_PORT = 8000;

  private final Network network = Network.newNetwork();

  /**
   * Database with the same name and credentials as on the compose stand. The MariaDB driver 4.x tries
   * TLS by default and the container has none, hence {@code sslMode=disable}.
   */
  private final MariaDBContainer db = new MariaDBContainer(DB_IMAGE)
      .withNetwork(network)
      .withNetworkAliases(DB_ALIAS)
      .withDatabaseName("toolshop")
      .withUsername("user")
      .withPassword("root")
      .withUrlParam("sslMode", "disable");

  /**
   * Laravel API. {@code artisan serve} does not pass the container environment to its workers, so the
   * database host is written into the {@code .env} of the image instead of {@code DB_HOST}. Four PHP
   * workers match the four parallel test classes, a single worker would serve the requests one by one.
   * The container counts as started when {@code /status} answers 200, i.e. after migrations and seeding.
   */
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

  /**
   * Starts the database, then the API (through {@code dependsOn}), and waits until the API answers.
   *
   * @return this stand, for chaining
   * @throws org.testcontainers.containers.ContainerLaunchException if Docker is not running or the API
   *                                                                does not answer within 3 minutes
   */
  public ToolshopStand start() {
    api.start();
    return this;
  }

  /**
   * Base URL of the API on the host.
   *
   * @return e.g. {@code http://localhost:32771}; the port is random
   */
  public String apiUrl() {
    return "http://" + api.getHost() + ":" + api.getMappedPort(API_PORT);
  }

  /**
   * JDBC URL of the database on the host, for the MariaDB driver.
   *
   * @return e.g. {@code jdbc:mariadb://localhost:32770/toolshop?sslMode=disable}
   */
  public String dbUrl() { return db.getJdbcUrl(); }
  /**
   * Database user.
   *
   * @return user name
   */
  public String dbUser() { return db.getUsername(); }
  /**
   * Password of {@link #dbUser()}.
   *
   * @return database password
   */
  public String dbPassword() { return db.getPassword(); }

  /**
   * Stops the API, then the database, and removes the network.
   */
  @Override
  public void close() {
    api.stop();
    db.stop();
    network.close();
  }
}