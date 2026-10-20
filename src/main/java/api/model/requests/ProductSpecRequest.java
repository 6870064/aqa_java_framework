package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code POST /products/{id}/specs}.
 *
 * <p>A required field set to {@code null} is sent as {@code null}, so negative tests can use it.
 * The optional {@code specUnit} is left out of the JSON when {@code null}.
 *
 * @param specName  name of the specification, up to 100 characters
 * @param specValue value, up to 255 characters
 * @param specUnit  unit, up to 30 characters, optional
 */
public record ProductSpecRequest(
    @JsonProperty("spec_name") String specName,
    @JsonProperty("spec_value") String specValue,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("spec_unit") String specUnit) {

  /**
   * @param specName new name, may be {@code null}
   * @return a copy of this request with only the name replaced
   */
  public ProductSpecRequest withSpecName(String specName) {
    return new ProductSpecRequest(specName, specValue, specUnit);
  }

  /**
   * @param specValue new value, may be {@code null}
   * @return a copy of this request with only the value replaced
   */
  public ProductSpecRequest withSpecValue(String specValue) {
    return new ProductSpecRequest(specName, specValue, specUnit);
  }

  /**
   * @param specUnit new unit, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the unit replaced
   */
  public ProductSpecRequest withSpecUnit(String specUnit) {
    return new ProductSpecRequest(specName, specValue, specUnit);
  }
}
