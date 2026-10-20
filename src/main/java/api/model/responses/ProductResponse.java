package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Product returned by the API: an item of the catalogue page, the body of
 * {@code GET /products/{id}} and the 201 of {@code POST /products}. Unknown fields are ignored.
 * Fields an endpoint does not return stay {@code null} (for example {@code specs} outside
 * {@code GET /products/{id}}).
 *
 * @param id            product id (ULID)
 * @param name          name
 * @param description   description
 * @param price         price
 * @param locationOffer whether the product is a location offer
 * @param rental        whether the product is a rental
 * @param ecoFriendly   whether the product is eco friendly
 * @param inStock       whether the product is in stock
 * @param productImage  product image
 * @param category      category
 * @param brand         brand
 * @param specs         technical specifications
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductResponse(
    String id,
    String name,
    String description,
    Double price,
    @JsonProperty("is_location_offer") Boolean locationOffer,
    @JsonProperty("is_rental") Boolean rental,
    @JsonProperty("is_eco_friendly") Boolean ecoFriendly,
    @JsonProperty("in_stock") Boolean inStock,
    @JsonProperty("product_image") ProductImage productImage,
    Category category,
    Brand brand,
    List<ProductSpec> specs) {
}
