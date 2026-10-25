package helpers;

import api.model.requests.CategoryRequest;
import io.qameta.allure.Step;

import java.util.UUID;

/**
 * Creates valid {@link CategoryRequest}s for {@code POST /categories}.
 *
 * <p>Every call returns a root category with a unique name and a unique slug (the API rejects a
 * taken slug with 409), so each test owns its data and can find it by name (search) without
 * meeting data of other tests. A child is made with {@code valid().withParentId(parent.id())}.
 * Negative tests build their invalid request from {@link #valid()} and replace the one field under
 * test.
 */
public final class CategoryRequestFactory {

  /** Largest name the API accepts. */
  public static final int MAX_NAME_LENGTH = 120;
  /** Largest slug the API accepts. */
  public static final int MAX_SLUG_LENGTH = 120;

  private CategoryRequestFactory() {
  }

  /**
   * A valid root category: the name is the unique word followed by "Tools", the slug is the
   * unique word.
   *
   * @return a new request, never {@code null}
   */
  @Step("Build a valid category request")
  public static CategoryRequest valid() {
    String word = uniqueWord();
    return new CategoryRequest(word + " Tools", word, null);
  }

  /**
   * A single word that no other call returns and that the search finds as one token: letters and
   * digits only, longer than the 3 characters below which the API searches by substring. It is
   * also a valid slug.
   *
   * @return a new unique word, for example {@code aqa3f9c1d2e7b4a}
   */
  @Step("Generate a unique word")
  public static String uniqueWord() {
    return "aqa" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  /**
   * A valid slug of the given length that is still unique: the unique word padded with letters.
   *
   * @param length number of characters, at least the length of {@link #uniqueWord()}
   * @return a new unique slug
   */
  @Step("Build a slug of {length} characters")
  public static String slugOfLength(int length) {
    String word = uniqueWord();
    return word + "a".repeat(length - word.length());
  }

  /**
   * @param length number of characters
   * @return a string of {@code length} letters {@code a}
   */
  @Step("Build a text of {length} characters")
  public static String ofLength(int length) {
    return "a".repeat(length);
  }
}
