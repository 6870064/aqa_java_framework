package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Technical specification of a product, returned in {@code specs} by {@code GET /products/{id}}
 * and by the {@code /products/{id}/specs} endpoints. Unknown fields are ignored.
 *
 * @param id        specification id
 * @param productId id of the product the specification belongs to
 * @param specName  name, for example {@code Length}
 * @param specValue value, for example {@code 200}
 * @param specUnit  unit, for example {@code mm}; {@code null} if the value has none
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductSpec(
    String id,
    @JsonProperty("product_id") String productId,
    @JsonProperty("spec_name") String specName,
    @JsonProperty("spec_value") String specValue,
    @JsonProperty("spec_unit") String specUnit) {
}
