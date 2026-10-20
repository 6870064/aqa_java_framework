package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Technical specification of a product, returned in {@code specs} by {@code GET /products/{id}}.
 * Unknown fields are ignored.
 *
 * @param id        specification id
 * @param specName  name, for example {@code Length}
 * @param specValue value, for example {@code 200}
 * @param specUnit  unit, for example {@code mm}; {@code null} if the value has none
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductSpec(
    String id,
    @JsonProperty("spec_name") String specName,
    @JsonProperty("spec_value") String specValue,
    @JsonProperty("spec_unit") String specUnit) {
}
