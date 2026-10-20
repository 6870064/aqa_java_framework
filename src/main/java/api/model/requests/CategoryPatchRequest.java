package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code PATCH /categories/{id}}. Every field is optional: only the fields that
 * are not {@code null} are sent, and the API changes only those.
 *
 * @param name     new name, up to 120 characters, no subscript or superscript characters
 * @param slug     new slug: letters, digits, {@code -} and {@code _}, up to 120 characters, unique
 * @param parentId id of the new parent category
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CategoryPatchRequest(
    String name,
    String slug,
    @JsonProperty("parent_id") String parentId) {

  /**
   * @param name new name
   * @return a request that changes only the name
   */
  public static CategoryPatchRequest ofName(String name) {
    return new CategoryPatchRequest(name, null, null);
  }

  /**
   * @param slug new slug
   * @return a request that changes only the slug
   */
  public static CategoryPatchRequest ofSlug(String slug) {
    return new CategoryPatchRequest(null, slug, null);
  }

  /**
   * @param parentId id of the new parent
   * @return a request that changes only the parent
   */
  public static CategoryPatchRequest ofParentId(String parentId) {
    return new CategoryPatchRequest(null, null, parentId);
  }
}
