package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Row of {@code GET /reports/average-sales-per-week}. Unknown fields are ignored.
 *
 * @param week    week number, 1 to 52
 * @param average average total of the completed invoices of the week, 0 if there are none
 * @param amount  number of the completed invoices of the week
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WeekSales(
    Integer week,
    BigDecimal average,
    Integer amount) {
}
