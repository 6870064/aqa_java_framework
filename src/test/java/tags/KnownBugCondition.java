package tags;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

/**
 * JUnit condition behind {@link KnownBug}: disables an annotated test or class with the bug as the
 * reason, unless the system property {@code knownBugs} is {@code true}.
 */
public class KnownBugCondition implements ExecutionCondition {

  @Override
  public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
    return AnnotationSupport.findAnnotation(context.getElement(), KnownBug.class)
        .map(bug -> Boolean.getBoolean("knownBugs")
            ? ConditionEvaluationResult.enabled("knownBugs=true: checking " + bug.value())
            : ConditionEvaluationResult.disabled("Known bug: " + bug.value()))
        .orElse(ConditionEvaluationResult.enabled("no @KnownBug"));
  }
}
