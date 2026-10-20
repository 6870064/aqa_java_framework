package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * One entry of {@code GET /product-specs/names}: a distinct specification name with all the
 * values it has across the catalogue. Unknown fields are ignored.
 *
 * @param name   specification name, for example {@code Length}
 * @param values distinct values of that name, for example {@code 200}
 * @param unit   unit of the first stored specification with that name, {@code null} if it has
 *               none; with mixed units it is not reliable
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductSpecName(
    String name,
    List<String> values,
    String unit) {
}
