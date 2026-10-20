package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Product brand: the body of the {@code /brands} endpoints and the {@code brand} nested in
 * {@link ProductResponse}. Unknown fields are ignored; {@code slug} is {@code null} where the
 * endpoint does not return it (the product list, search and related products).
 *
 * @param id   brand id
 * @param name brand name
 * @param slug URL-friendly name, unique
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Brand(
    String id,
    String name,
    String slug) {
}
