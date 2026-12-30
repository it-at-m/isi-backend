package de.muenchen.isi.api.dto.search.request;

import de.muenchen.isi.infrastructure.entity.enums.lookup.AnlassPlanung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusAbfrage;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusInfrastruktureinrichtung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Verfahrensstand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

@Data
public class SearchQueryDto {

    @NotNull
    private String searchQuery;

    @NotNull
    private Boolean selectBauleitplanverfahren;

    @NotNull
    private Boolean selectBaugenehmigungsverfahren;

    @NotNull
    private Boolean selectWeiteresVerfahren;

    @NotNull
    private Boolean selectBauvorhaben;

    @NotNull
    private Boolean selectGrundschule;

    @NotNull
    private Boolean selectGsNachmittagBetreuung;

    @NotNull
    private Boolean selectHausFuerKinder;

    @NotNull
    private Boolean selectHort;

    @NotNull
    private Boolean selectTagesheim;

    @NotNull
    private Boolean selectKindergarten;

    @NotNull
    private Boolean selectKinderkrippe;

    @NotNull
    private Boolean selectMittelschule;

    @NotNull
    private Boolean selectNachbarschaftstreff;

    private List<String> filterStadtbezirkNummer;

    private List<String> filterKitaplanungsbereichKitaPlbT;

    private List<Long> filterGrundschulsprengelNummer;

    private List<Long> filterMittelschulsprengelNummer;

    private Integer filterRealisierungsbeginnVon;

    private Integer filterRealisierungsbeginnBis;

    private Boolean filterNurEigeneAbfragen;

    /**
     * Einschränkung auf die Vorgänge, die der Nutzer laut Bearbeitungshistorie erstellt oder bearbeitet hat.
     */
    private Boolean filterNurEigeneVorgaenge;

    /**
     * Einschränkung der Infrastruktureinrichtungen auf die, welche der Nutzer laut Bearbeitungshistorie erstellt oder
     * bearbeitet hat. Die Infrastruktureinrichtungen sind dabei vom Filter auf den Abfragestatus ausgenommen, sodass
     * die gefilterten Abfragen zusammen mit den eigenen Infrastruktureinrichtungen gesucht werden können.
     * Abfragen und Vorhaben bleiben von dieser Einschränkung unberührt.
     */
    private Boolean filterNurEigeneInfrastruktureinrichtungen;

    private List<StatusAbfrage> filterStatusAbfrage;

    private UncertainBoolean filterSobonRelevant;

    private Integer filterWeGesamtVon;

    private Integer filterWeGesamtBis;

    private BigDecimal filterGfWohnenGeplantVon;

    private BigDecimal filterGfWohnenGeplantBis;

    private List<Verfahrensstand> filterVerfahrensstand;

    private List<StatusInfrastruktureinrichtung> filterInfrastruktureinrichtungStatus;

    private List<AnlassPlanung> filterAnlassPlanung;

    @Positive
    private Integer page;

    @Positive
    private Integer pageSize;
}
