package de.muenchen.isi;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Die Tests mit Datenbank starten PostGIS per Testcontainers und brauchen dafür Docker oder Podman. Der Runner der
 * GitLab-Pipeline hat keine Container-Umgebung, deshalb laufen diese Tests dort nicht, lokal und auf GitHub schon.
 * Betroffen sind alle Spring-Tests (das Profil unittest verwendet die Testcontainers-Datenbank) und Tests mit
 * {@link NeedsDB}.
 *
 * <p>Wird über {@code junit-platform.properties} automatisch für alle Tests registriert.
 */
public class DBTestCondition implements ExecutionCondition {

    static final String GITLAB_CI = "GITLAB_CI";

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(final ExtensionContext context) {
        final var brauchtDatenbank = context
            .getTestClass()
            .map(
                testClass ->
                    AnnotationSupport.isAnnotated(testClass, SpringBootTest.class) ||
                    AnnotationSupport.isAnnotated(testClass, NeedsDB.class)
            )
            .orElse(false);
        if (brauchtDatenbank && "true".equals(System.getenv(GITLAB_CI))) {
            return ConditionEvaluationResult.disabled(
                "Test mit Datenbank: Die GitLab-Pipeline hat keine Container-Umgebung für Testcontainers"
            );
        }
        return ConditionEvaluationResult.enabled("Kein Test mit Datenbank oder nicht in der GitLab-Pipeline");
    }
}
