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

public final class DbClient {
  private DbClient() {
  }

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

  public static <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
    List<T> rows = query(sql, mapper, params);
    if (rows.size() > 1) {
      throw new IllegalStateException("Expected at most one row, got " + rows.size() + ": " + sql);
    }
    return rows.stream().findFirst();
  }

  private static Connection connect() throws SQLException {
    Connection connection =
        DriverManager.getConnection(Config.dbUrl(), Config.dbUser(), Config.dbPassword());
    connection.setReadOnly(true);
    return connection;
  }
}
