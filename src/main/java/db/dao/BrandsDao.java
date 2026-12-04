package db.dao;

import db.DbClient;

import java.util.Optional;

/**
 * Read access to the {@code brands} table, used to verify what the {@code /brands} API wrote.
 */
public class BrandsDao {

  /**
   * Finds a brand by its id.
   *
   * @param id brand id (ULID)
   * @return the row, or empty if there is no brand with this id (e.g. after a delete)
   */
  public Optional<BrandRow> findById(String id) {
    return DbClient.queryOne(
        "SELECT id, name, slug FROM brands WHERE id = ?",
        rs -> new BrandRow(rs.getString("id"),
            rs.getString("name"),
            rs.getString("slug")),
        id);
  }
}
