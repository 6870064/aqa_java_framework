package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Row of {@code GET /reports/total-sales-per-country}. Unknown fields are ignored.
 *
 * @param totalSales     sum of the totals of the completed invoices of the country (the API sends
 *                       it as a string)
 * @param billingCountry country of the invoice billing address
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CountrySales(
    @JsonProperty("total_sales") BigDecimal totalSales,
    @JsonProperty("billing_country") String billingCountry) {
}
