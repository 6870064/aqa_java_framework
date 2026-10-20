package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code POST /categories} and {@code PUT /categories/{id}}.
 *
 * <p>{@code name} and {@code slug} are required for {@code POST}; a field set to {@code null} is
 * sent as {@code null}, so negative tests can use it. The optional {@code parentId} is left out of
 * the JSON when {@code null}: the category then has no parent (for {@code PUT}: keeps its parent).
 *
 * @param name     category name, up to 120 characters, no subscript or superscript characters
 * @param slug     unique URL-friendly name: letters, digits, {@code -} and {@code _}, up to 120
 *                 characters
 * @param parentId id of the parent category, optional
 */
public record CategoryRequest(
    String name,
    String slug,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("parent_id") String parentId) {

  /**
   * @param name new name, may be {@code null}
   * @return a copy of this request with only the name replaced
   */
  public CategoryRequest withName(String name) {
    return new CategoryRequest(name, slug, parentId);
  }

  /**
   * @param slug new slug, may be {@code null}
   * @return a copy of this request with only the slug replaced
   */
  public CategoryRequest withSlug(String slug) {
    return new CategoryRequest(name, slug, parentId);
  }

  /**
   * @param parentId new parent id, may be {@code null} (then it is not sent)
   * @return a copy of this request with only the parent replaced
   */
  public CategoryRequest withParentId(String parentId) {
    return new CategoryRequest(name, slug, parentId);
  }
}
