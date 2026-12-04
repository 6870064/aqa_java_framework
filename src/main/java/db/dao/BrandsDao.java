package db.dao;

import db.DbClient;

import java.util.Optional;

public class BrandsDao {

  public Optional<BrandRow> findById(String id) {
    return DbClient.queryOne(
        "SELECT id, name, slug FROM brands WHERE id = ?",
        rs -> new BrandRow(rs.getString("id"),
            rs.getString("name"),
            rs.getString("slug")),
        id);
  }
}
