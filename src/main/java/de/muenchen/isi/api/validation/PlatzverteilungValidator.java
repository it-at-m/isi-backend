/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2026
 */
package de.muenchen.isi.api.validation;

import de.muenchen.isi.api.dto.common.PlatzverteilungEintragDto;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

public class PlatzverteilungValidator
    implements ConstraintValidator<PlatzverteilungValid, List<PlatzverteilungEintragDto>>
{

    public static final int REQUIRED_SUM = 100;

    /**
     * Eine leere Liste bedeutet: alle Plätze gehören zum Planungsbereich, in dem die Einrichtung liegt.
     * Fehlende Werte einzelner Einträge prüfen die Constraints von {@link PlatzverteilungEintragDto}.
     *
     * @param value   die zu prüfende Platzverteilung.
     * @param context in welchem die Validierung stattfindet.
     * @return true, wenn die Liste leer ist oder die Anteile genau 100 ergeben und kein Planungsbereich doppelt vorkommt.
     */
    @Override
    public boolean isValid(final List<PlatzverteilungEintragDto> value, final ConstraintValidatorContext context) {
        if (value == null || value.isEmpty()) {
            return true;
        }
        final var planungsbereiche = new HashSet<String>();
        var summe = 0;
        for (final var eintrag : value) {
            if (eintrag == null) {
                return false;
            }
            final var planungsbereich = StringUtils.trimToNull(eintrag.getPlanungsbereich());
            if (planungsbereich != null && !planungsbereiche.add(planungsbereich)) {
                return false;
            }
            summe += Objects.requireNonNullElse(eintrag.getAnteil(), 0);
        }
        return summe == REQUIRED_SUM;
    }
}
