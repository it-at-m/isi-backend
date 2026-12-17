/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2022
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
public class HausFuerKinderModel extends InfrastruktureinrichtungModel {

    private Einrichtungstraeger einrichtungstraeger;

    private Integer fertigstellungsmonat; // MM

    private UncertainBoolean sobonRelevant;

    private Boolean muenchnerKitafoerderung;

    private Boolean miniKita;

    private Boolean kitz;

    private Boolean integrationseinrichtung;

    private String nameTraeger;

    private Integer gesamtplaetzeNachBE;

    private Integer kinderkrippenplaetzeNachBE;

    private Integer ueberregionaleKinderkrippenplaetze;

    private Integer belegungKinderkrippenplaetze;

    private Integer sollBelegungKinderkrippenplaetzeKePlus;

    private Integer sollBelegungKinderkrippenplaetze;

    private Integer integrationsplaetzeKinderkrippeKePlus;

    private Integer integrationsplaetzeKinderkrippe;

    private Integer belegungIntegrationsplaetzeKinderkrippe;

    private Integer kindergartenplaetzeNachBE;

    private Integer ueberregionaleKindergartenplaetze;

    private Integer belegungKindergartenplaetze;

    private Integer sollBelegungKindergartenplaetzeKePlus;

    private Integer sollBelegungKindergartenplaetze;

    private Integer integrationsplaetzeKindergartenKePlus;

    private Integer integrationsplaetzeKindergarten;

    private Integer belegungIntegrationsplaetzeKindergarten;

    private Integer hortplaetzeNachBE;

    private Integer ueberregionaleHortplaetze;

    private Integer belegungHortplaetze;

    private Integer sollBelegungHortplaetzeKePlus;

    private Integer sollBelegungHortplaetze;

    private Integer integrationsplaetzeHortKePlus;

    private Integer integrationsplaetzeHort;

    private Integer belegungIntegrationsplaetzeHort;

    private String linkKePlus;

    private List<PlatzverteilungEintragModel> verteilungKitaplanungsbereiche = new ArrayList<>();

    private List<PlatzverteilungEintragModel> verteilungGrundschulsprengel = new ArrayList<>();
}
