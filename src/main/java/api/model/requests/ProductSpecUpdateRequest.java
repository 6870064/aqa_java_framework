package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code PUT /products/{id}/specs/{specId}}. Every field is optional: only the
 * fields that are not {@code null} are sent, and the API changes only those (a spec has no
 * separate PATCH).
 *
 * @param specName  new name, up to 100 characters
 * @param specValue new value, up to 255 characters
 * @param specUnit  new unit, up to 30 characters
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductSpecUpdateRequest(
    @JsonProperty("spec_name") String specName,
    @JsonProperty("spec_value") String specValue,
    @JsonProperty("spec_unit") String specUnit) {

  /**
   * @param specName new name
   * @return a request that changes only the name
   */
  public static ProductSpecUpdateRequest ofName(String specName) {
    return new ProductSpecUpdateRequest(specName, null, null);
  }

  /**
   * @param specValue new value
   * @return a request that changes only the value
   */
  public static ProductSpecUpdateRequest ofValue(String specValue) {
    return new ProductSpecUpdateRequest(null, specValue, null);
  }

  /**
   * @param specUnit new unit
   * @return a request that changes only the unit
   */
  public static ProductSpecUpdateRequest ofUnit(String specUnit) {
    return new ProductSpecUpdateRequest(null, null, specUnit);
  }
}
