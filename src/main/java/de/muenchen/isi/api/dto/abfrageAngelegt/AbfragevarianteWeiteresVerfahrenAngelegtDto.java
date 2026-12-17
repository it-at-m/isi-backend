/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2022
 */
package de.muenchen.isi.api.dto.abfrageAngelegt;

import de.muenchen.isi.api.dto.BauabschnittDto;
import de.muenchen.isi.api.validation.EarliestBaurateIsRealisierungVonValid;
import de.muenchen.isi.api.validation.NotUnspecified;
import de.muenchen.isi.api.validation.RealisierungVonDistributionWeiteresVerfahrenValid;
import de.muenchen.isi.api.validation.TechnicalAttributesValid;
import de.muenchen.isi.api.validation.Vollstaendig;
import de.muenchen.isi.api.validation.WeGfDistributionWeiteresVerfahrenValid;
import de.muenchen.isi.api.validation.WesentlicheRechtsgrundlageWeiteresVerfahrenValid;
import de.muenchen.isi.infrastructure.entity.enums.lookup.ArtAbfrage;
import de.muenchen.isi.infrastructure.entity.enums.lookup.WesentlicheRechtsgrundlage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.Data;

@Data
@EarliestBaurateIsRealisierungVonValid(groups = Vollstaendig.class)
@WeGfDistributionWeiteresVerfahrenValid(groups = Vollstaendig.class)
@RealisierungVonDistributionWeiteresVerfahrenValid(groups = Vollstaendig.class)
public class AbfragevarianteWeiteresVerfahrenAngelegtDto implements AbfragevarianteAngelegtDto {

    private UUID id;

    private Long version;

    @NotUnspecified
    private ArtAbfrage artAbfragevariante;

    @NotNull
    private Integer abfragevariantenNr;

    @NotNull
    @NotBlank(groups = Vollstaendig.class)
    @Size(max = 30, message = "Es sind maximal {max} Zeichen erlaubt")
    private String name;

    private LocalDate satzungsbeschluss;

    @NotEmpty(groups = Vollstaendig.class)
    private List<
        @WesentlicheRechtsgrundlageWeiteresVerfahrenValid @NotNull WesentlicheRechtsgrundlage
    > wesentlicheRechtsgrundlage;

    @Size(max = 1000, message = "Es sind maximal {max} Zeichen erlaubt")
    private String wesentlicheRechtsgrundlageFreieEingabe;

    @Size(max = 1000, message = "Es sind maximal {max} Zeichen erlaubt")
    private String wesentlicheRechtsgrundlageAngabenZurBefreiung;

    @NotNull(groups = Vollstaendig.class)
    @Min(1900)
    @Max(2100)
    private Integer realisierungVon;

    // Geschossfläche Wohnen

    private BigDecimal gfWohnenGesamt;

    private BigDecimal gfWohnenBaurechtlichGenehmigt;

    private BigDecimal gfWohnenBaurechtlichFestgesetzt;

    private BigDecimal gfWohnenSobonUrsaechlich;

    private BigDecimal gfWohnenBestandswohnbaurecht;

    @NotNull
    private Boolean gfWohnenSonderwohnformen;

    private BigDecimal gfWohnenStudentischesWohnen;

    private BigDecimal gfWohnenSeniorinnenWohnen;

    private BigDecimal gfWohnenWeiteresNichtInfrastrukturrelevantesWohnen;

    @Size(max = 200, message = "Es sind maximal {max} Zeichen erlaubt")
    private String gfAnmerkung;

    // Anzahl Wohneinheiten

    private Integer weGesamt;

    private Integer weBaurechtlichGenehmigt;

    private Integer weBaurechtlichFestgesetzt;

    @NotNull
    private Boolean weSonderwohnformen;

    private Integer weStudentischesWohnen;

    private Integer weSeniorinnenWohnen;

    private Integer weWeiteresNichtInfrastrukturrelevantesWohnen;

    @Size(max = 200, message = "Es sind maximal {max} Zeichen erlaubt")
    private String weAnmerkung;

    @TechnicalAttributesValid
    private List<@Valid @NotNull BauabschnittDto> bauabschnitte;
}
