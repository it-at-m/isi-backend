/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2022
 */
package de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung;

import de.muenchen.isi.infrastructure.entity.common.PlatzverteilungEintrag;
import de.muenchen.isi.infrastructure.entity.enums.lookup.ArtGsNachmittagBetreuung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Einrichtungstraeger;
import de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp;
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
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.type.SqlTypes;

@Entity
@DiscriminatorValue(InfrastruktureinrichtungTyp.Values.GS_NACHMITTAG_BETREUUNG)
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Indexed
public class GsNachmittagBetreuung extends Infrastruktureinrichtung {

    // TBD: Grundschulsprengel

    @Enumerated(EnumType.STRING)
    @Column
    private ArtGsNachmittagBetreuung artGsNachmittagBetreuung;

    @Column(nullable = false)
    private Integer anzahlHortPlaetze;

    @Column(nullable = false)
    private Integer anzahlHortGruppen;

    private Integer wohnungsnaheHortPlaetze;

    @Enumerated(EnumType.STRING)
    @Column
    private Einrichtungstraeger einrichtungstraeger;

    /**
     * Abweichende Verteilung der Plätze auf Grundschulsprengel (ISI2-876).
     * Leer bedeutet: alle Plätze gehören zum Planungsbereich der Verortung.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "verteilung_grundschulsprengel", columnDefinition = "jsonb")
    private List<PlatzverteilungEintrag> verteilungGrundschulsprengel = new ArrayList<>();
}
