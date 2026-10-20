package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Row of {@code GET /reports/average-sales-per-month}. Unknown fields are ignored.
 *
 * @param month   month number, 1 to 12
 * @param average average total of the completed invoices of the month, 0 if there are none
 * @param amount  number of the completed invoices of the month
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MonthSales(
    Integer month,
    BigDecimal average,
    Integer amount) {
}
