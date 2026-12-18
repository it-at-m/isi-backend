/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2026
 */
package de.muenchen.isi.api.dto.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PlatzverteilungEintragDto {

    /**
     * Kitaplanungsbereich ({@code kitaPlbT}) oder Nummer des Grundschulsprengels.
     */
    @NotBlank
    private String planungsbereich;

    /**
     * Anteil in ganzen Prozent.
     */
    @NotNull
    @Min(1)
    @Max(100)
    private Integer anteil;
}
