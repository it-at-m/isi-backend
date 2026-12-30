/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2026
 */
package de.muenchen.isi.domain.model.infrastruktureinrichtung;

import de.muenchen.isi.domain.model.common.PlatzverteilungEintragModel;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Einrichtungstraeger;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class HortModel extends InfrastruktureinrichtungModel {

    private Einrichtungstraeger einrichtungstraeger;

    private Integer fertigstellungsmonat; // MM

    private UncertainBoolean sobonRelevant;

    private Boolean muenchnerKitafoerderung;

    private Boolean regionalhort;

    private Boolean integrationseinrichtung;

    private String nameTraeger;

    private Integer gesamtplaetzeNachBE;

    private Integer hortplaetzeNachBE;

    private Integer belegungHortplaetze;

    private Integer ueberregionaleHortplaetze;

    private Integer sollBelegungHortplaetzeKePlus;

    private Integer sollBelegungHortplaetze;

    private Integer integrationsplaetzeHortKePlus;

    private Integer integrationsplaetzeHort;

    private Integer belegungIntegrationsplaetzeHort;

    private String linkKePlus;

    private List<PlatzverteilungEintragModel> verteilungGrundschulsprengel = new ArrayList<>();
}
