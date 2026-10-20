package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Favorite product of a user: the 201 of {@code POST /favorites}, the body of
 * {@code GET /favorites/{id}} and an item of {@code GET /favorites}. Unknown fields are ignored;
 * {@code product} is only in the list.
 *
 * @param id        favorite id (ULID)
 * @param userId    id of the user the favorite belongs to
 * @param productId id of the favorite product
 * @param product   the product itself, only in the list
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FavoriteResponse(
    String id,
    @JsonProperty("user_id") String userId,
    @JsonProperty("product_id") String productId,
    ProductResponse product) {
}
