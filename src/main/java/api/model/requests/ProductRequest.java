package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code POST /products} and {@code PUT /products/{id}}.
 *
 * <p>A required field set to {@code null} is sent as {@code null}, so negative tests can use it.
 * The optional {@code description} is left out of the JSON when {@code null}, because the API
 * answers 422 to an explicit {@code null} there.
 *
 * @param name           product name, up to 120 characters, no subscript or superscript characters
 * @param description    description, up to 1250 characters, optional
 * @param price          price
 * @param categoryId     id of an existing category
 * @param brandId        id of an existing brand
 * @param locationOffer  whether the product is a location offer
 * @param rental         whether the product is a rental
 * @param productImageId id of an existing product image
 * @param stock          units in stock, optional: left out of the JSON when {@code null}, and a
 *                       product created without it is out of stock and cannot be put in a cart
 */
public record ProductRequest(
    String name,
    @JsonInclude(JsonInclude.Include.NON_NULL) String description,
    Double price,
    @JsonProperty("category_id") String categoryId,
    @JsonProperty("brand_id") String brandId,
    @JsonProperty("is_location_offer") Boolean locationOffer,
    @JsonProperty("is_rental") Boolean rental,
    @JsonProperty("product_image_id") String productImageId,
    @JsonInclude(JsonInclude.Include.NON_NULL) Integer stock) {

  /**
   * @param name new name, may be {@code null}
   * @return a copy of this request with only the name replaced
   */
  public ProductRequest withName(String name) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }

  /**
   * @param description new description, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the description replaced
   */
  public ProductRequest withDescription(String description) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }

  /**
   * @param price new price, may be {@code null}
   * @return a copy of this request with only the price replaced
   */
  public ProductRequest withPrice(Double price) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }

  /**
   * @param categoryId new category id, may be {@code null}
   * @return a copy of this request with only the category replaced
   */
  public ProductRequest withCategoryId(String categoryId) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }

  /**
   * @param brandId new brand id, may be {@code null}
   * @return a copy of this request with only the brand replaced
   */
  public ProductRequest withBrandId(String brandId) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }

  /**
   * @param locationOffer new location offer flag, may be {@code null}
   * @return a copy of this request with only the location offer flag replaced
   */
  public ProductRequest withLocationOffer(Boolean locationOffer) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }

  /**
   * @param rental new rental flag, may be {@code null}
   * @return a copy of this request with only the rental flag replaced
   */
  public ProductRequest withRental(Boolean rental) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }

  /**
   * @param productImageId new product image id, may be {@code null}
   * @return a copy of this request with only the product image replaced
   */
  public ProductRequest withProductImageId(String productImageId) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }

  /**
   * @param stock new stock, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the stock replaced
   */
  public ProductRequest withStock(Integer stock) {
    return new ProductRequest(name, description, price, categoryId, brandId, locationOffer, rental,
        productImageId, stock);
  }
}
