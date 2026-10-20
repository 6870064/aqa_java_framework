package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Row of {@code GET /reports/top10-purchased-products}. Unknown fields are ignored.
 *
 * @param name  product name
 * @param count how many invoice lines contain the product
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductPurchases(
    String name,
    Integer count) {
}
