package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Request body of {@code PATCH /brands/{id}}. Both fields are optional: only the fields that are
 * not {@code null} are sent, and the API changes only those.
 *
 * @param name new name, up to 120 characters, no subscript or superscript characters
 * @param slug new slug: letters, digits, {@code -} and {@code _}, up to 120 characters, unique
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record BrandPatchRequest(
    String name,
    String slug) {

  /**
   * @param name new name
   * @return a request that changes only the name
   */
  public static BrandPatchRequest ofName(String name) {
    return new BrandPatchRequest(name, null);
  }

  /**
   * @param slug new slug
   * @return a request that changes only the slug
   */
  public static BrandPatchRequest ofSlug(String slug) {
    return new BrandPatchRequest(null, slug);
  }
}
