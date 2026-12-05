package tags;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Marks a test that fails because of a known bug in Toolshop, not in the test.
 *
 * <p>Such a test is skipped with the reason {@code Known bug: <value>}, which JUnit, Surefire and
 * Allure show as the skip message, so the run stays green while the bug stays visible. It also gets
 * the JUnit tag {@code known-bug}. Run with {@code -DknownBugs=true} to execute these tests and see
 * which bugs have been fixed.
 *
 * <pre>{@code
 * @Test
 * @KnownBug("BUG: POST /brands returns 201 without a token (expected 401)")
 * void createBrandWithoutTokenTest() { ... }
 * }</pre>
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Tag("known-bug")
@ExtendWith(KnownBugCondition.class)
public @interface KnownBug {
  /** What is wrong in the application: shown as the skip reason in the reports. */
  String value();
}
