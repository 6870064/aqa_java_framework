package db;

import config.Config;
import io.qameta.allure.Allure;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Minimal JDBC helper for read-only checks of the Toolshop database (MariaDB 10.6 on the stand).
 *
 * <p>Tests change data only through the API and use the database to verify what the API does not
 * show: hidden columns, rows that must be gone, counters. That is why every connection is opened
 * read-only, and no ORM or connection pool is used: one short connection per query is enough for a
 * handful of checks and keeps the layer easy to read.
 *
 * <p>Every query is an Allure step named after the SQL, with two attachments: the SQL with its
 * parameters, and the rows it returned. Parameters are always bound through
 * {@link PreparedStatement}, never concatenated into the SQL.
 *
 * <p>Connection settings come from {@link Config#dbUrl()}, {@link Config#dbUser()} and
 * {@link Config#dbPassword()}.
 */
public final class DbClient {
  private DbClient() {
  }

  /**
   * Runs a {@code SELECT} and maps every row of the result.
   *
   * @param sql    SQL with {@code ?} placeholders
   * @param mapper turns the current row of the {@link ResultSet} into an object
   * @param params values of the placeholders, in order
   * @param <T>    type of a mapped row
   * @return mapped rows in the order the database returned them; empty if none
   * @throws java.sql.SQLException (rethrown unchecked by Allure) if the connection or the query
   *                               fails
   */
  public static <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
    return Allure.step("DB: " + sql, () -> {
      Allure.addAttachment("SQL", "text/plain",
          sql + "\n\nparams: " + Arrays.toString(params));
      List<T> rows = new ArrayList<>();
      try (Connection connection = connect();
           PreparedStatement statement = connection.prepareStatement(sql)) {
        for (int i = 0; i < params.length; i++) {
          statement.setObject(i + 1, params[i]);
        }
        try (ResultSet rs = statement.executeQuery()) {
          while (rs.next()) {
            rows.add(mapper.map(rs));
          }
        }
      }
      Allure.addAttachment("Rows", "text/plain", rows.size() + " row(s)\n"
          + rows.stream().map(String::valueOf).collect(Collectors.joining("\n")));
      return rows;
    });
  }

  /**
   * Runs a {@code SELECT} that is expected to find at most one row, e.g. a lookup by primary key.
   *
   * @param sql    SQL with {@code ?} placeholders
   * @param mapper turns the row into an object
   * @param params values of the placeholders, in order
   * @param <T>    type of the mapped row
   * @return the row, or empty if nothing matched
   * @throws IllegalStateException if the query returned more than one row
   */
  public static <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
    List<T> rows = query(sql, mapper, params);
    if (rows.size() > 1) {
      throw new IllegalStateException("Expected at most one row, got " + rows.size() + ": " + sql);
    }
    return rows.stream().findFirst();
  }

  /**
   * Opens a new read-only connection with the settings from {@link Config}.
   *
   * @return open connection; the caller closes it
   * @throws SQLException if the database cannot be reached or refuses the credentials
   */
  private static Connection connect() throws SQLException {
    Connection connection =
        DriverManager.getConnection(Config.dbUrl(), Config.dbUser(), Config.dbPassword());
    connection.setReadOnly(true);
    return connection;
  }
}
