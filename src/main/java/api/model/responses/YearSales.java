package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Row of {@code GET /reports/total-sales-of-years}. Unknown fields are ignored.
 *
 * @param year  calendar year
 * @param total sum of the totals of the completed invoices of the year, 0 for a year without any
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record YearSales(
    Integer year,
    BigDecimal total) {
}
