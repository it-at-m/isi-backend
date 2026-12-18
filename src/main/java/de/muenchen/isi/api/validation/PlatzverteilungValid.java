/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2026
 */
package de.muenchen.isi.api.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Eine Platzverteilung ist leer oder ihre Anteile ergeben zusammen genau 100 % und jeder Planungsbereich kommt nur einmal vor.
 */
@Target({ ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PlatzverteilungValidator.class)
@Documented
public @interface PlatzverteilungValid {
    String message() default "Die Anteile der Platzverteilung müssen zusammen 100 % ergeben und jeder Planungsbereich darf nur einmal vorkommen.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
