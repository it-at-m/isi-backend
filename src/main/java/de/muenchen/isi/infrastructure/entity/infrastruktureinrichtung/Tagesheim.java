/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2026
 */
package de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung;

import de.muenchen.isi.infrastructure.entity.common.PlatzverteilungEintrag;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Einrichtungstraeger;
import de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.GenericField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.type.SqlTypes;

@Entity
@DiscriminatorValue(InfrastruktureinrichtungTyp.Values.TAGESHEIM)
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Indexed
public class Tagesheim extends Infrastruktureinrichtung {

    @Enumerated(EnumType.STRING)
    @Column
    private Einrichtungstraeger einrichtungstraeger;

    @Column
    private Integer fertigstellungsmonat; // MM

    @GenericField(name = "integrationseinrichtung")
    @Column
    private Boolean integrationseinrichtung;

    @Column(name = "gesamtplaetze_nach_be")
    private Integer gesamtplaetzeNachBE;

    @Column(name = "tagesheimplaetze_nach_be")
    private Integer tagesheimplaetzeNachBE;

    @Column
    private Integer belegungTagesheimplaetze;

    @Column
    private Integer ueberregionaleTagesheimplaetze;

    @Column
    private Integer sollBelegungTagesheimplaetzeKePlus;

    @Column
    private Integer sollBelegungTagesheimplaetze;

    @Column
    private Integer integrationsplaetzeTagesheimKePlus;

    @Column
    private Integer integrationsplaetzeTagesheim;

    @Column
    private Integer belegungIntegrationsplaetzeTagesheim;

    @Column(name = "link_ke_plus")
    private String linkKePlus;
}
