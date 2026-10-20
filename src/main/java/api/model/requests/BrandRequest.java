package api.model.requests;

/**
 * Request body of {@code POST /brands} and {@code PUT /brands/{id}}.
 *
 * <p>Both fields are required for {@code POST}; a field set to {@code null} is sent as
 * {@code null}, so negative tests can use it.
 *
 * @param name brand name, up to 120 characters, no subscript or superscript characters
 * @param slug unique URL-friendly name: letters, digits, {@code -} and {@code _}, up to 120
 *             characters
 */
public record BrandRequest(
    String name,
    String slug) {

  /**
   * @param name new name, may be {@code null}
   * @return a copy of this request with only the name replaced
   */
  public BrandRequest withName(String name) {
    return new BrandRequest(name, slug);
  }

  /**
   * @param slug new slug, may be {@code null}
   * @return a copy of this request with only the slug replaced
   */
  public BrandRequest withSlug(String slug) {
    return new BrandRequest(name, slug);
  }
}
