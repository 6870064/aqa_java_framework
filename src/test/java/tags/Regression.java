package tags;

import org.junit.jupiter.api.Tag;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a test (or a class) as part of the regression suite. It sits on the base test classes, so
 * every test inherits it and the smoke tests belong to the regression suite as well. CI selects it
 * with {@code -Dgroups=regression}.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Tag("regression")
public @interface Regression {
}
