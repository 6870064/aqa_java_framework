package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Image of a product, nested in {@link ProductResponse}. Unknown fields are ignored.
 *
 * @param id         image id
 * @param fileName   file name of the picture
 * @param title      image title
 * @param byName     author of the picture
 * @param sourceName site the picture comes from
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductImage(
    String id,
    @JsonProperty("file_name") String fileName,
    String title,
    @JsonProperty("by_name") String byName,
    @JsonProperty("source_name") String sourceName) {
}
