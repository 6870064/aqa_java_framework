package db.dao;

/**
 * A row of the {@code brands} table, only with the columns the tests check.
 *
 * @param id   ULID primary key, the same value the API returns as {@code id}
 * @param name brand name
 * @param slug unique URL slug
 */
public record BrandRow(String id, String name, String slug) {
}
