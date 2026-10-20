package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Cart returned by {@code GET /carts/{id}}. Unknown fields are ignored.
 *
 * @param id                           cart id (ULID)
 * @param additionalDiscountPercentage cart discount in percent: 15 when the cart holds both a
 *                                     rental and a regular product, otherwise {@code null}
 * @param lat                          latitude the cart was created with, or {@code null}
 * @param lng                          longitude the cart was created with, or {@code null}
 * @param cartItems                    lines of the cart
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CartResponse(
    String id,
    @JsonProperty("additional_discount_percentage") Integer additionalDiscountPercentage,
    Double lat,
    Double lng,
    @JsonProperty("cart_items") List<CartItem> cartItems) {
}
