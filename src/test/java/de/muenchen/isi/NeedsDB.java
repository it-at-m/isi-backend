package de.muenchen.isi;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Kennzeichnet Tests ohne Spring-Kontext, die trotzdem eine Datenbank per Testcontainers brauchen.
 * Spring-Tests brauchen die Kennzeichnung nicht. Siehe {@link DBTestCondition}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface NeedsDB {}
