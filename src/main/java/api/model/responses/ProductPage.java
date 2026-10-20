package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * One page of products, returned by {@code GET /products} and {@code GET /products/search}.
 * Unknown fields are ignored.
 *
 * @param currentPage 1-based number of this page
 * @param data        products of this page
 * @param from        1-based index of the first product on the page, {@code null} for an empty page
 * @param to          1-based index of the last product on the page, {@code null} for an empty page
 * @param lastPage    number of the last page
 * @param perPage     page size
 * @param total       number of products matching the request on all pages
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductPage(
    @JsonProperty("current_page") Integer currentPage,
    List<ProductResponse> data,
    Integer from,
    Integer to,
    @JsonProperty("last_page") Integer lastPage,
    @JsonProperty("per_page") Integer perPage,
    Integer total) {
}
