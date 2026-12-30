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
@DiscriminatorValue(InfrastruktureinrichtungTyp.Values.HORT)
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Indexed
public class Hort extends Infrastruktureinrichtung {

    @Enumerated(EnumType.STRING)
    @Column
    private Einrichtungstraeger einrichtungstraeger;

    @Column
    private Integer fertigstellungsmonat; // MM

    @GenericField(name = "sobon_relevant_filter")
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(255) not null")
    private UncertainBoolean sobonRelevant;

    @GenericField(name = "muenchner_kitafoerderung_filter")
    @Column
    private Boolean muenchnerKitafoerderung;

    @GenericField(name = "regionalhort")
    @Column
    private Boolean regionalhort;

    @GenericField(name = "integrationseinrichtung")
    @Column
    private Boolean integrationseinrichtung;

    @Column
    private String nameTraeger;

    @Column(name = "gesamtplaetze_nach_be")
    private Integer gesamtplaetzeNachBE;

    @Column(name = "hortplaetze_nach_be")
    private Integer hortplaetzeNachBE;

    @Column
    private Integer belegungHortplaetze;

    @Column
    private Integer ueberregionaleHortplaetze;

    @Column
    private Integer sollBelegungHortplaetzeKePlus;

    @Column
    private Integer sollBelegungHortplaetze;

    @Column
    private Integer integrationsplaetzeHortKePlus;

    @Column
    private Integer integrationsplaetzeHort;

    @Column
    private Integer belegungIntegrationsplaetzeHort;

    @Column(name = "link_ke_plus")
    private String linkKePlus;

    /**
     * Abweichende Verteilung der Hortplätze auf Grundschulsprengel (ISI2-876).
     * Leer bedeutet: alle Plätze gehören zum Planungsbereich der Verortung.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "verteilung_grundschulsprengel", columnDefinition = "jsonb")
    private List<PlatzverteilungEintrag> verteilungGrundschulsprengel = new ArrayList<>();
}
