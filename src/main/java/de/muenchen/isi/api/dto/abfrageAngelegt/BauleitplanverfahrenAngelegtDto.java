package de.muenchen.isi.api.dto.abfrageAngelegt;

import de.muenchen.isi.api.dto.common.AdresseDto;
import de.muenchen.isi.api.dto.common.VerortungMultiPolygonDto;
import de.muenchen.isi.api.dto.filehandling.DokumentDto;
import de.muenchen.isi.api.validation.HasAllowedNumberOfDocuments;
import de.muenchen.isi.api.validation.NotUnspecified;
import de.muenchen.isi.api.validation.Start42VerfahrenValid;
import de.muenchen.isi.api.validation.VerfahrensstandBauleitplanverfahrenValid;
import de.muenchen.isi.api.validation.Vollstaendig;
import de.muenchen.isi.infrastructure.entity.enums.lookup.SobonVerfahrensgrundsaetzeJahr;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Verfahrensstand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Start42VerfahrenValid(groups = Vollstaendig.class)
public class BauleitplanverfahrenAngelegtDto extends AbfrageAngelegtDto {

    @Size(max = 255, message = "Es sind maximal {max} Zeichen erlaubt")
    private String bebauungsplannummer;

    @NotNull
    @NotUnspecified
    private UncertainBoolean sobonRelevant;

    private SobonVerfahrensgrundsaetzeJahr sobonJahr;

    @NotNull
    @NotUnspecified(groups = Vollstaendig.class)
    @VerfahrensstandBauleitplanverfahrenValid
    private Verfahrensstand verfahrensstand;

    @Size(max = 1000, message = "Es sind maximal {max} Zeichen erlaubt")
    private String verfahrensstandFreieEingabe;

    @Valid
    private AdresseDto adresse;

    @Valid
    private VerortungMultiPolygonDto verortung;

    @HasAllowedNumberOfDocuments
    private List<@Valid DokumentDto> dokumente;

    @NotNull
    @Future(groups = Vollstaendig.class, message = "Die Bearbeitungsfrist muss in der Zukunft liegen.")
    private LocalDate fristBearbeitung;

    @NotNull
    private UncertainBoolean mitzeichnungBeschlussentwurf;

    private LocalDate start42Verfahren;

    @NotNull
    private Boolean start42VerfahrenDatumUnbekannt;

    @NotEmpty(groups = Vollstaendig.class)
    @Size(max = 5)
    private List<@Valid @NotNull AbfragevarianteBauleitplanverfahrenAngelegtDto> abfragevariantenBauleitplanverfahren;
}
