/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2026
 */
package de.muenchen.isi.infrastructure.entity.common;

import lombok.Data;

/**
 * Anteil der Plätze einer Einrichtung, der einem Planungsbereich zugeordnet ist.
 * Wird als Element einer jsonb-Liste gespeichert (ISI2-876).
 */
@Data
public class PlatzverteilungEintrag {

    /**
     * Kitaplanungsbereich ({@code kitaPlbT}) oder Nummer des Grundschulsprengels.
     */
    private String planungsbereich;

    /**
     * Anteil in ganzen Prozent.
     */
    private Integer anteil;
}
