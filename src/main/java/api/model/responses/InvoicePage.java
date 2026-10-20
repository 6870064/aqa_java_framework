package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * One page of invoices, returned by {@code GET /invoices} and by the invoice search. Unknown fields
 * are ignored.
 *
 * @param currentPage 1-based number of this page
 * @param data        invoices of this page, newest first
 * @param from        1-based index of the first invoice on the page, {@code null} for an empty page
 * @param to          1-based index of the last invoice on the page, {@code null} for an empty page
 * @param lastPage    number of the last page
 * @param perPage     page size
 * @param total       number of invoices the caller may see, on all pages
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InvoicePage(
    @JsonProperty("current_page") Integer currentPage,
    List<InvoiceResponse> data,
    Integer from,
    Integer to,
    @JsonProperty("last_page") Integer lastPage,
    @JsonProperty("per_page") Integer perPage,
    Integer total) {
}
