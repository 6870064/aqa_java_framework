package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code PATCH /products/{id}}. Every field is optional: only the fields that are
 * not {@code null} are sent, and the API changes only those.
 *
 * @param name           new name, up to 120 characters, no subscript or superscript characters
 * @param description    new description, up to 1250 characters
 * @param price          new price
 * @param categoryId     id of an existing category
 * @param brandId        id of an existing brand
 * @param locationOffer  new location offer flag
 * @param rental         new rental flag
 * @param productImageId id of an existing product image
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductPatchRequest(
    String name,
    String description,
    Double price,
    @JsonProperty("category_id") String categoryId,
    @JsonProperty("brand_id") String brandId,
    @JsonProperty("is_location_offer") Boolean locationOffer,
    @JsonProperty("is_rental") Boolean rental,
    @JsonProperty("product_image_id") String productImageId) {

  /**
   * @param name new name
   * @return a request that changes only the name
   */
  public static ProductPatchRequest ofName(String name) {
    return new ProductPatchRequest(name, null, null, null, null, null, null, null);
  }

  /**
   * @param description new description
   * @return a request that changes only the description
   */
  public static ProductPatchRequest ofDescription(String description) {
    return new ProductPatchRequest(null, description, null, null, null, null, null, null);
  }

  /**
   * @param price new price
   * @return a request that changes only the price
   */
  public static ProductPatchRequest ofPrice(double price) {
    return new ProductPatchRequest(null, null, price, null, null, null, null, null);
  }
}
