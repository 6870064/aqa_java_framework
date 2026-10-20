package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One line of an invoice: a product of the cart with the price it had. Unknown fields are ignored.
 *
 * @param id                 line id
 * @param productId          id of the product
 * @param unitPrice          price of one item when the invoice was made
 * @param quantity           number of items
 * @param discountPercentage location discount of the line, {@code null} if none
 * @param discountedPrice    price after that discount, {@code null} if none
 * @param product            the product, with fewer fields than the catalogue gives
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InvoiceLine(
    String id,
    @JsonProperty("product_id") String productId,
    @JsonProperty("unit_price") Double unitPrice,
    Integer quantity,
    @JsonProperty("discount_percentage") Double discountPercentage,
    @JsonProperty("discounted_price") Double discountedPrice,
    ProductResponse product) {
}
