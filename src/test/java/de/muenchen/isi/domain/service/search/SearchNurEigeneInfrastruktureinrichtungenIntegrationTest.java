package de.muenchen.isi.domain.service.search;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;

import de.muenchen.isi.IsiBackendApplication;
import de.muenchen.isi.TestConstants;
import de.muenchen.isi.domain.exception.EntityNotFoundException;
import de.muenchen.isi.domain.model.enums.SortAttribute;
import de.muenchen.isi.domain.model.search.request.SearchQueryAndSortingModel;
import de.muenchen.isi.domain.model.search.response.AbfrageSearchResultModel;
import de.muenchen.isi.domain.model.search.response.BauvorhabenSearchResultModel;
import de.muenchen.isi.domain.model.search.response.InfrastruktureinrichtungSearchResultModel;
import de.muenchen.isi.domain.model.search.response.SearchResultModel;
import de.muenchen.isi.infrastructure.entity.Bauvorhaben;
import de.muenchen.isi.infrastructure.entity.WeiteresVerfahren;
import de.muenchen.isi.infrastructure.entity.common.BearbeitendePerson;
import de.muenchen.isi.infrastructure.entity.common.Bearbeitungshistorie;
import de.muenchen.isi.infrastructure.entity.enums.BearbeitungsArt;
import de.muenchen.isi.infrastructure.entity.enums.lookup.AnlassPlanung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusAbfrage;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusInfrastruktureinrichtung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Verfahrensstand;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Kinderkrippe;
import de.muenchen.isi.infrastructure.repository.AbfrageRepository;
import de.muenchen.isi.infrastructure.repository.BauvorhabenRepository;
import de.muenchen.isi.infrastructure.repository.InfrastruktureinrichtungRepository;
import de.muenchen.isi.security.AuthenticationUtils;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.hibernate.search.engine.search.sort.dsl.SortOrder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.junit.jupiter.EnabledIf;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Prüft gegen ein echtes Elasticsearch den Filter {@code filterNurEigeneInfrastruktureinrichtungen}, den der
 * Schnellfilter "Alle" der Startseite der Bedarfsmeldung nutzt: Abfragen im gewählten Status und die eigenen
 * Infrastruktureinrichtungen werden gemeinsam gefunden.
 */
@EnabledIf(expression = "#{environment.getProperty('run.local.integration.test') == 'true'}")
@SpringBootTest(classes = { IsiBackendApplication.class })
@ActiveProfiles(profiles = { TestConstants.SPRING_UNIT_TEST_PROFILE, TestConstants.SPRING_NO_SECURITY_PROFILE })
class SearchNurEigeneInfrastruktureinrichtungenIntegrationTest {

    // Gleiches Image und gleiche Einstellungen wie im SearchAnalyzerIntegrationTest.
    private static final ElasticsearchContainer ELASTICSEARCH = new ElasticsearchContainer(
        DockerImageName.parse("docker.io/library/elasticsearch:8.11.4").asCompatibleSubstituteFor(
            "docker.elastic.co/elasticsearch/elasticsearch"
        )
    )
        .withEnv("xpack.security.enabled", "false")
        .withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m");

    static {
        ELASTICSEARCH.start();
    }

    @DynamicPropertySource
    static void elasticsearchProperties(final DynamicPropertyRegistry registry) {
        registry.add("spring.jpa.properties.hibernate.search.enabled", () -> "true");
        registry.add("spring.jpa.properties.hibernate.search.backend.hosts", ELASTICSEARCH::getHttpHostAddress);
        // Die gespeicherten Entitäten müssen unmittelbar nach dem Commit suchbar sein.
        registry.add("spring.jpa.properties.hibernate.search.indexing.plan.synchronization.strategy", () -> "sync");
    }

    private static final String EIGENE_EMAIL = "bedarfsmeldung@muenchen.de";

    @Autowired
    private EntitySearchService entitySearchService;

    @Autowired
    private AbfrageRepository abfrageRepository;

    @Autowired
    private BauvorhabenRepository bauvorhabenRepository;

    @Autowired
    private InfrastruktureinrichtungRepository infrastruktureinrichtungRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private AuthenticationUtils authenticationUtils;

    @BeforeEach
    void speichereVorgaenge() {
        Mockito.doReturn(false).when(authenticationUtils).isOnlyRoleAnwender();
        // Abweichende Schreibweise, die Emailadressen werden ohne Beachtung der Groß- und Kleinschreibung verglichen.
        Mockito.doReturn("Bedarfsmeldung@Muenchen.de").when(authenticationUtils).getEmail();

        abfrageRepository.saveAndFlush(
            createAbfrage("Abfrage Bedarfsmeldung", StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG)
        );
        abfrageRepository.saveAndFlush(createAbfrage("Abfrage angelegt", StatusAbfrage.ANGELEGT));
        bauvorhabenRepository.saveAndFlush(createBauvorhaben());
        infrastruktureinrichtungRepository.saveAndFlush(createKinderkrippe("Kinderkrippe eigen", EIGENE_EMAIL));
        infrastruktureinrichtungRepository.saveAndFlush(createKinderkrippe("Kinderkrippe fremd", "andere@muenchen.de"));
    }

    @AfterEach
    void loescheVorgaenge() {
        infrastruktureinrichtungRepository.deleteAll();
        abfrageRepository.deleteAll();
        bauvorhabenRepository.deleteAll();
    }

    @Test
    void findetAbfragenImStatusUndEigeneInfrastruktureinrichtungen() {
        final var suche = createSuche(false);
        suche.setFilterStatusAbfrage(List.of(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG));
        suche.setFilterNurEigeneInfrastruktureinrichtungen(true);

        assertThat(suche(suche), containsInAnyOrder("Abfrage Bedarfsmeldung", "Kinderkrippe eigen"));
    }

    @Test
    void findetOhneStatusfilterAlleAbfragenUndEigeneInfrastruktureinrichtungen() {
        final var suche = createSuche(false);
        suche.setFilterNurEigeneInfrastruktureinrichtungen(true);

        assertThat(
            suche(suche),
            containsInAnyOrder("Abfrage Bedarfsmeldung", "Abfrage angelegt", "Kinderkrippe eigen")
        );
    }

    /**
     * Ohne den Filter schließt der Filter auf den Abfragestatus die Infrastruktureinrichtungen weiterhin aus, z.B. bei
     * der Suche über das Filterpanel.
     */
    @Test
    void ohneFilterSchliesstDerStatusfilterInfrastruktureinrichtungenAus() {
        final var suche = createSuche(false);
        suche.setFilterStatusAbfrage(List.of(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG));

        assertThat(suche(suche), containsInAnyOrder("Abfrage Bedarfsmeldung"));

        suche.setFilterStatusAbfrage(null);
        assertThat(
            suche(suche),
            containsInAnyOrder("Abfrage Bedarfsmeldung", "Abfrage angelegt", "Kinderkrippe eigen", "Kinderkrippe fremd")
        );
    }

    /**
     * Vorhaben sind von der Einschränkung auf die eigenen Infrastruktureinrichtungen nicht betroffen. Für sie gilt der
     * Filter auf den Abfragestatus unverändert.
     */
    @Test
    void vorhabenBleibenUnberuehrt() {
        final var suche = createSuche(true);
        suche.setFilterNurEigeneInfrastruktureinrichtungen(true);

        assertThat(
            suche(suche),
            containsInAnyOrder("Abfrage Bedarfsmeldung", "Abfrage angelegt", "Vorhaben", "Kinderkrippe eigen")
        );

        suche.setFilterStatusAbfrage(List.of(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG));
        assertThat(suche(suche), containsInAnyOrder("Abfrage Bedarfsmeldung", "Kinderkrippe eigen"));
    }

    /**
     * Ohne Infrastruktureinrichtungen im Suchscope existiert deren Indexfeld in keinem Index. Die Suche darf dann
     * nicht mit HSEARCH000610 abbrechen und der Statusfilter gilt weiterhin.
     */
    @Test
    void ohneInfrastruktureinrichtungenImSuchscope() {
        final var suche = createSuche(false);
        suche.setSelectKinderkrippe(false);
        suche.setFilterStatusAbfrage(List.of(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG));
        suche.setFilterNurEigeneInfrastruktureinrichtungen(true);

        assertThat(suche(suche), containsInAnyOrder("Abfrage Bedarfsmeldung"));
    }

    /**
     * Ohne Abfragen im Suchscope existiert das Indexfeld des Abfragestatus in keinem Index. Die Suche darf dann nicht
     * mit HSEARCH000610 abbrechen.
     */
    @Test
    void ohneAbfragenImSuchscope() {
        final var suche = createSuche(false);
        suche.setSelectWeiteresVerfahren(false);
        suche.setFilterStatusAbfrage(List.of(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG));
        suche.setFilterNurEigeneInfrastruktureinrichtungen(true);

        assertThat(suche(suche), containsInAnyOrder("Kinderkrippe eigen"));
    }

    /**
     * Führt die Suche wie im Produktivbetrieb innerhalb einer Transaktion aus und liefert die Namen der Treffer.
     */
    private List<String> suche(final SearchQueryAndSortingModel suche) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            try {
                return getNamen(entitySearchService.searchForEntities(suche).getSearchResults());
            } catch (final EntityNotFoundException exception) {
                throw new IllegalStateException(exception);
            }
        });
    }

    private static SearchQueryAndSortingModel createSuche(final boolean mitVorhaben) {
        // Wie das Frontend werden alle Objektarten explizit an- oder abgewählt.
        final var suche = new SearchQueryAndSortingModel();
        suche.setSelectBauleitplanverfahren(false);
        suche.setSelectBaugenehmigungsverfahren(false);
        suche.setSelectWeiteresVerfahren(true);
        suche.setSelectBauvorhaben(mitVorhaben);
        suche.setSelectGrundschule(false);
        suche.setSelectGsNachmittagBetreuung(false);
        suche.setSelectHausFuerKinder(false);
        suche.setSelectHort(false);
        suche.setSelectTagesheim(false);
        suche.setSelectKindergarten(false);
        suche.setSelectKinderkrippe(true);
        suche.setSelectMittelschule(false);
        suche.setSelectNachbarschaftstreff(false);
        suche.setSortBy(SortAttribute.CREATED_DATE_TIME);
        suche.setSortOrder(SortOrder.DESC);
        return suche;
    }

    private static List<String> getNamen(final List<SearchResultModel> suchergebnisse) {
        return suchergebnisse
            .stream()
            .map(
                suchergebnis ->
                    switch (suchergebnis) {
                        case AbfrageSearchResultModel abfrage -> abfrage.getName();
                        case BauvorhabenSearchResultModel bauvorhaben -> bauvorhaben.getNameVorhaben();
                        case InfrastruktureinrichtungSearchResultModel einrichtung -> einrichtung.getNameEinrichtung();
                        default -> throw new IllegalStateException("Unerwartetes Suchergebnis " + suchergebnis);
                    }
            )
            .toList();
    }

    private static WeiteresVerfahren createAbfrage(final String name, final StatusAbfrage statusAbfrage) {
        final var abfrage = new WeiteresVerfahren();
        abfrage.setName(name);
        abfrage.setStatusAbfrage(statusAbfrage);
        abfrage.setSub("1234");
        abfrage.setVerfahrensstand(Verfahrensstand.UNSPECIFIED);
        abfrage.setFristBearbeitung(LocalDate.of(2026, 12, 31));
        abfrage.setSobonRelevant(UncertainBoolean.FALSE);
        abfrage.setMitzeichnungBeschlussentwurf(UncertainBoolean.FALSE);
        return abfrage;
    }

    private static Bauvorhaben createBauvorhaben() {
        final var bauvorhaben = new Bauvorhaben();
        bauvorhaben.setNameVorhaben("Vorhaben");
        bauvorhaben.setVerfahrensstand(Verfahrensstand.UNSPECIFIED);
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        return bauvorhaben;
    }

    private static Kinderkrippe createKinderkrippe(final String name, final String emailErsteller) {
        final var person = new BearbeitendePerson();
        person.setName(name);
        person.setEmail(emailErsteller);
        final var eintrag = new Bearbeitungshistorie();
        eintrag.setArt(BearbeitungsArt.ERSTELLT);
        eintrag.setZeitpunkt(LocalDateTime.of(2026, 12, 1, 8, 0));
        eintrag.setBearbeitendePerson(person);

        final var kinderkrippe = new Kinderkrippe();
        kinderkrippe.setNameEinrichtung(name);
        kinderkrippe.setStatus(StatusInfrastruktureinrichtung.UNSPECIFIED);
        kinderkrippe.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        kinderkrippe.setSobonRelevant(UncertainBoolean.FALSE);
        kinderkrippe.getBearbeitungshistorie().add(eintrag);
        return kinderkrippe;
    }
}
