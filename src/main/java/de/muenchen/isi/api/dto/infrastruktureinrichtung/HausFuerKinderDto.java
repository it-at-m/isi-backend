/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2022
 */
package de.muenchen.isi.api.dto.infrastruktureinrichtung;

import de.muenchen.isi.api.dto.common.PlatzverteilungEintragDto;
import de.muenchen.isi.api.validation.PlatzverteilungValid;
import de.muenchen.isi.api.validation.WohnungsnahePlaetzeValid;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Einrichtungstraeger;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@WohnungsnahePlaetzeValid
public class HausFuerKinderDto extends InfrastruktureinrichtungDto {

    private Integer anzahlKinderkrippePlaetze;

    private Integer anzahlKindergartenPlaetze;

    private Integer anzahlHortPlaetze;

    private Integer anzahlKinderkrippeGruppen;

    private Integer anzahlKindergartenGruppen;

    private Integer anzahlHortGruppen;

    private Integer wohnungsnaheKinderkrippePlaetze;

    private Integer wohnungsnaheKindergartenPlaetze;

    private Integer wohnungsnaheHortPlaetze;

    private Einrichtungstraeger einrichtungstraeger;

    @Valid
    @PlatzverteilungValid
    private List<PlatzverteilungEintragDto> verteilungKitaplanungsbereiche = new ArrayList<>();

    @Valid
    @PlatzverteilungValid
    private List<PlatzverteilungEintragDto> verteilungGrundschulsprengel = new ArrayList<>();
}
