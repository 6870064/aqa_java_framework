package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Row of {@code GET /reports/top10-best-selling-categories}. Unknown fields are ignored.
 *
 * @param categoryName name of the category
 * @param totalEarned  sum of the unit prices sold in the category (the API sends it as a string)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CategoryEarnings(
    @JsonProperty("category_name") String categoryName,
    @JsonProperty("total_earned") BigDecimal totalEarned) {
}
