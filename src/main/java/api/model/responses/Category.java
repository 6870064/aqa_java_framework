package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Product category: the body of the {@code /categories} endpoints and the {@code category} nested
 * in {@link ProductResponse}. Unknown fields are ignored. Fields an endpoint does not return stay
 * {@code null}: {@code slug} in search and related products, {@code parentId} and
 * {@code subCategories} outside the {@code /categories} endpoints, {@code parentId} also in the
 * 201 of {@code POST /categories} when no parent was sent.
 *
 * @param id            category id
 * @param name          category name
 * @param slug          URL-friendly name, unique
 * @param parentId      id of the parent category, {@code null} for a root category
 * @param subCategories children, nested to any depth; empty for a leaf; only in the tree and
 *                      search endpoints
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Category(
    String id,
    String name,
    String slug,
    @JsonProperty("parent_id") String parentId,
    @JsonProperty("sub_categories") List<Category> subCategories) {
}
