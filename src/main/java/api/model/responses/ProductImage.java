package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Image of a product: an item of {@code GET /images} and the {@code product_image} nested in
 * {@link ProductResponse}. Unknown fields are ignored.
 *
 * @param id         image id
 * @param fileName   file name of the picture
 * @param title      image title
 * @param byName     author of the picture
 * @param byUrl      page of the author
 * @param sourceName site the picture comes from
 * @param sourceUrl  page of the picture on that site
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductImage(
    String id,
    @JsonProperty("file_name") String fileName,
    String title,
    @JsonProperty("by_name") String byName,
    @JsonProperty("by_url") String byUrl,
    @JsonProperty("source_name") String sourceName,
    @JsonProperty("source_url") String sourceUrl) {
}
