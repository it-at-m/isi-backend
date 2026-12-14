/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2026
 */
package de.muenchen.isi.domain.model.common;

import lombok.Data;

@Data
public class PlatzverteilungEintragModel {

    private String planungsbereich;

    private Integer anteil;
}
