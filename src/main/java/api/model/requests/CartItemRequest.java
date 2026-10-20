package api.model.requests;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code POST /carts/{id}} (add an item) and
 * {@code PUT /carts/{id}/product/quantity} (set the quantity of an item).
 *
 * <p>Both fields are required; a field set to {@code null} is sent as {@code null}, so negative
 * tests can use it.
 *
 * @param productId id of an existing product
 * @param quantity  quantity, 1 to 99
 */
public record CartItemRequest(
    @JsonProperty("product_id") String productId,
    Integer quantity) {
}
