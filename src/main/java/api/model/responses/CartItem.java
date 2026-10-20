package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One line of a cart, nested in {@link CartResponse}. Unknown fields are ignored.
 *
 * @param id                 cart item id
 * @param cartId             id of the cart it belongs to
 * @param productId          id of the product
 * @param quantity           quantity
 * @param discountPercentage location discount of this item in percent; {@code null} for a cart
 *                           without coordinates, 0 when the coordinates match no city
 * @param discountedPrice    unit price after the discount; only present when the discount is
 *                           above zero
 * @param product            the product
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CartItem(
    String id,
    @JsonProperty("cart_id") String cartId,
    @JsonProperty("product_id") String productId,
    Integer quantity,
    @JsonProperty("discount_percentage") Integer discountPercentage,
    @JsonProperty("discounted_price") Double discountedPrice,
    ProductResponse product) {
}
