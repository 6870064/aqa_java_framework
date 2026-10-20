package api.model.requests;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code POST /favorites}.
 *
 * <p>The field is required; {@code null} is sent as {@code null}, so negative tests can use it.
 *
 * @param productId id of an existing product
 */
public record FavoriteRequest(
    @JsonProperty("product_id") String productId) {
}
