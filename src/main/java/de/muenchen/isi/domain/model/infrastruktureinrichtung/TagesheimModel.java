/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2026
 */
package de.muenchen.isi.domain.model.infrastruktureinrichtung;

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
public class TagesheimModel extends InfrastruktureinrichtungModel {

    private Einrichtungstraeger einrichtungstraeger;

    private Integer fertigstellungsmonat; // MM

    private Boolean integrationseinrichtung;

    private Integer gesamtplaetzeNachBE;

    private Integer tagesheimplaetzeNachBE;

    private Integer belegungTagesheimplaetze;

    private Integer ueberregionaleTagesheimplaetze;

    private Integer sollBelegungTagesheimplaetzeKePlus;

    private Integer sollBelegungTagesheimplaetze;

    private Integer integrationsplaetzeTagesheimKePlus;

    private Integer integrationsplaetzeTagesheim;

    private Integer belegungIntegrationsplaetzeTagesheim;

    private String linkKePlus;
}
