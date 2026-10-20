package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Product brand, nested in {@link ProductResponse}. Unknown fields are ignored.
 *
 * @param id   brand id
 * @param name brand name
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Brand(
    String id,
    String name) {
}
