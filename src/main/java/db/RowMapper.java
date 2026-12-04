package db;

import java.sql.ResultSet;
import java.sql.SQLException;


/**
 * Maps the current row of a {@link ResultSet} to an object. Implemented with a lambda in a DAO, e.g.
 * {@code rs -> new BrandRow(rs.getString("id"), ...)}.
 *
 * @param <T> type of the mapped row
 */
 @FunctionalInterface
  public interface RowMapper<T> {
    /**
     * Reads the columns of the current row. Must not call {@link ResultSet#next()}: the cursor is
     * moved by {@link DbClient}.
     *
     * @param rs result set positioned on the row to map
     * @return the mapped row
     * @throws SQLException if a column cannot be read
     */
    T map(ResultSet rs) throws SQLException;
  }
