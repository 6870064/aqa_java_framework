package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Product category, nested in {@link ProductResponse}. Unknown fields are ignored; {@code slug}
 * is {@code null} where the endpoint does not return it (search, related).
 *
 * @param id   category id
 * @param name category name
 * @param slug URL-friendly name
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Category(
    String id,
    String name,
    String slug) {
}
