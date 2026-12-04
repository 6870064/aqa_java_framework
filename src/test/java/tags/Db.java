package tags;

import org.junit.jupiter.api.Tag;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a test (or a class) that checks the database directly over JDBC, in addition to the API.
 * Such tests need {@code DB_PASSWORD} (and the stand's port 3306). Select them with
 * {@code -Dgroups=db}, or leave them out with {@code -DexcludedGroups=db}.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Tag("db")
public @interface Db {
}