package de.muenchen.isi.domain.model.search.request;

import de.muenchen.isi.infrastructure.entity.enums.lookup.AnlassPlanung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusAbfrage;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusInfrastruktureinrichtung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Verfahrensstand;
import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

@Data
public class SearchQueryModel {

    private String searchQuery;

    private Boolean selectBauleitplanverfahren;

    private Boolean selectBaugenehmigungsverfahren;

    private Boolean selectWeiteresVerfahren;

    private Boolean selectBauvorhaben;

    private Boolean selectGrundschule;

    private Boolean selectGsNachmittagBetreuung;

    private Boolean selectHausFuerKinder;

    private Boolean selectHort;

    private Boolean selectTagesheim;

    private Boolean selectKindergarten;

    private Boolean selectKinderkrippe;

    private Boolean selectMittelschule;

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

    private Integer page;

    private Integer pageSize;
}
