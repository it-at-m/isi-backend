package de.muenchen.isi.domain.service.search;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import de.muenchen.isi.domain.mapper.SearchDomainMapper;
import de.muenchen.isi.domain.model.enums.SortAttribute;
import de.muenchen.isi.domain.model.search.request.AbfrageInfrastruktureinrichtungRecord;
import de.muenchen.isi.domain.model.search.request.AbfrageRecord;
import de.muenchen.isi.domain.model.search.request.AllObjectsRecord;
import de.muenchen.isi.domain.model.search.request.BauvorhabenAbfrageRecord;
import de.muenchen.isi.domain.model.search.request.BauvorhabenInfrastruktureinrichtungRecord;
import de.muenchen.isi.domain.model.search.request.BauvorhabenRecord;
import de.muenchen.isi.domain.model.search.request.InfrastrukturRecord;
import de.muenchen.isi.domain.model.search.request.SearchQueryAndSortingModel;
import de.muenchen.isi.domain.service.VerortungGeometrieService;
import de.muenchen.isi.infrastructure.entity.BaseEntity;
import de.muenchen.isi.infrastructure.entity.Baugenehmigungsverfahren;
import de.muenchen.isi.infrastructure.entity.Bauleitplanverfahren;
import de.muenchen.isi.infrastructure.entity.Bauvorhaben;
import de.muenchen.isi.infrastructure.entity.WeiteresVerfahren;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusAbfrage;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Grundschule;
import de.muenchen.isi.security.AuthenticationUtils;
import java.util.HashMap;
import java.util.List;
import org.hibernate.search.engine.search.predicate.dsl.SearchPredicateFactory;
import org.hibernate.search.engine.search.predicate.dsl.SimpleBooleanPredicateClausesCollector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EntitySearchServiceTest {

    private final SearchPreparationService searchPreparationService = new SearchPreparationService();

    @Mock
    private SearchDomainMapper searchDomainMapper;

    @Mock
    private AuthenticationUtils authenticationUtils;

    @Mock
    private VerortungGeometrieService verortungGeometrieService;

    private final EntitySearchService entitySearchService = new EntitySearchService(
        searchPreparationService,
        searchDomainMapper,
        verortungGeometrieService,
        authenticationUtils
    );

    @Test
    void prepareFilterGemeinsameAttributeNurEigeneVorgaenge() {
        final var authentifizierung = Mockito.mock(AuthenticationUtils.class);
        Mockito.when(authentifizierung.getEmail()).thenReturn("Bearbeiter@Muenchen.de");
        final var service = new EntitySearchService(
            searchPreparationService,
            searchDomainMapper,
            verortungGeometrieService,
            authentifizierung
        );
        final var filter = new HashMap<String, List<?>>();
        final var query = new SearchQueryAndSortingModel();
        query.setFilterNurEigeneVorgaenge(true);

        service.prepareFilterGemeinsameAttribute(filter, query);

        assertThat(filter.get(BaseEntity.INDEX_FIELD_BEARBEITER_EMAIL), is(List.of("bearbeiter@muenchen.de")));
    }

    /**
     * Die Wirkung der Einschränkung für Anwender auf die Suchergebnisse prüft {@link SearchAnwenderIntegrationTest}.
     */
    @Test
    void createFilterAbfragenFuerAnwenderOhneEinschraenkungFuerAndereRollen() {
        final var authentifizierung = Mockito.mock(AuthenticationUtils.class);
        Mockito.when(authentifizierung.isOnlyRoleAnwender()).thenReturn(false);
        final var service = new EntitySearchService(
            searchPreparationService,
            searchDomainMapper,
            verortungGeometrieService,
            authentifizierung
        );
        final var root = Mockito.mock(SimpleBooleanPredicateClausesCollector.class);
        final var function = Mockito.mock(SearchPredicateFactory.class);

        service.createFilterAbfragenFuerAnwender(List.of(WeiteresVerfahren.class), root, function);

        Mockito.verifyNoInteractions(root, function);
    }

    @Test
    void statusAbfrageFuerAnwenderEntsprichtDenErledigtenAbfragen() {
        assertThat(
            EntitySearchService.STATUS_ABFRAGE_FUER_ANWENDER,
            is(List.of(StatusAbfrage.ERLEDIGT_MIT_FACHREFERAT, StatusAbfrage.ERLEDIGT_OHNE_FACHREFERAT))
        );
    }

    @Test
    void prepareFilterGemeinsameAttributeOhneNurEigeneVorgaenge() {
        final var filter = new HashMap<String, List<?>>();

        entitySearchService.prepareFilterGemeinsameAttribute(filter, new SearchQueryAndSortingModel());

        assertThat(filter.containsKey(BaseEntity.INDEX_FIELD_BEARBEITER_EMAIL), is(false));
    }

    @Test
    void createAdaptedSearchQueryForSimpleQueryStringSearch() {
        var searchQuery = "  test-abc123 ?!\"dddds      abf1-test     \"testinger\"    ";
        var result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        assertThat(result, is("test* abc123* dddds* abf1* test* testinger*"));

        searchQuery = "The 2 QUICK Brown-Foxes jumped over the lazy dog's bone.";
        result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        assertThat(result, is("The* 2* QUICK* Brown* Foxes* jumped* over* the* lazy* dog's* bone*"));

        searchQuery = "     ";
        result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        assertThat(result, is(""));

        searchQuery = "";
        result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        assertThat(result, is(""));

        searchQuery = null;
        result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        assertThat(result, is(""));
    }

    @Test
    void tokenizeAccordingUnicodeAnnex29() {
        var searchQuery = "The 2 QUICK Brown-Foxes jumped over the lazy dog's bone. | and this is a \"test\"";
        var result = entitySearchService.tokenizeAccordingUnicodeAnnex29(searchQuery);
        assertThat(
            result,
            is(
                List.of(
                    "The",
                    "2",
                    "QUICK",
                    "Brown",
                    "Foxes",
                    "jumped",
                    "over",
                    "the",
                    "lazy",
                    "dog's",
                    "bone",
                    "and",
                    "this",
                    "is",
                    "a",
                    "test"
                )
            )
        );

        searchQuery = "      ";
        result = entitySearchService.tokenizeAccordingUnicodeAnnex29(searchQuery);
        assertThat(result, is(List.of()));

        searchQuery = "";
        result = entitySearchService.tokenizeAccordingUnicodeAnnex29(searchQuery);
        assertThat(result, is(List.of()));

        searchQuery = "., -   , :    .  .";
        result = entitySearchService.tokenizeAccordingUnicodeAnnex29(searchQuery);
        assertThat(result, is(List.of()));
    }

    @Test
    void calculateOffsetOrNullIfNoPaginationRequired() {
        var searchQueryAndSortingModel = new SearchQueryAndSortingModel();
        searchQueryAndSortingModel.setPage(null);
        searchQueryAndSortingModel.setPageSize(null);
        var result = entitySearchService.calculateOffsetOrNullIfNoPaginationRequired(searchQueryAndSortingModel);
        assertThat(result, is(nullValue()));

        searchQueryAndSortingModel = new SearchQueryAndSortingModel();
        searchQueryAndSortingModel.setPage(100);
        searchQueryAndSortingModel.setPageSize(null);
        result = entitySearchService.calculateOffsetOrNullIfNoPaginationRequired(searchQueryAndSortingModel);
        assertThat(result, is(nullValue()));

        searchQueryAndSortingModel = new SearchQueryAndSortingModel();
        searchQueryAndSortingModel.setPage(null);
        searchQueryAndSortingModel.setPageSize(100);
        result = entitySearchService.calculateOffsetOrNullIfNoPaginationRequired(searchQueryAndSortingModel);
        assertThat(result, is(nullValue()));

        searchQueryAndSortingModel.setPage(1);
        searchQueryAndSortingModel.setPageSize(20);
        result = entitySearchService.calculateOffsetOrNullIfNoPaginationRequired(searchQueryAndSortingModel);
        assertThat(result, is(0));

        searchQueryAndSortingModel.setPage(1);
        searchQueryAndSortingModel.setPageSize(20);
        result = entitySearchService.calculateOffsetOrNullIfNoPaginationRequired(searchQueryAndSortingModel);
        assertThat(result, is(0));

        searchQueryAndSortingModel.setPage(2);
        searchQueryAndSortingModel.setPageSize(20);
        result = entitySearchService.calculateOffsetOrNullIfNoPaginationRequired(searchQueryAndSortingModel);
        assertThat(result, is(20));

        searchQueryAndSortingModel.setPage(3);
        searchQueryAndSortingModel.setPageSize(20);
        result = entitySearchService.calculateOffsetOrNullIfNoPaginationRequired(searchQueryAndSortingModel);
        assertThat(result, is(40));
    }

    @Test
    void calculateNumberOfPages() {
        var result = entitySearchService.calculateNumberOfPages(100, 20);
        assertThat(result, is(5L));

        result = entitySearchService.calculateNumberOfPages(101, 20);
        assertThat(result, is(6L));

        result = entitySearchService.calculateNumberOfPages(99, 20);
        assertThat(result, is(5L));

        result = entitySearchService.calculateNumberOfPages(1, 20);
        assertThat(result, is(1L));

        result = entitySearchService.calculateNumberOfPages(20, 20);
        assertThat(result, is(1L));

        result = entitySearchService.calculateNumberOfPages(0, 20);
        assertThat(result, is(0L));
    }

    @Test
    void determineRecordClass() {
        var s1 = new SearchQueryAndSortingModel();
        s1.setSelectBauleitplanverfahren(true);
        s1.setSelectBaugenehmigungsverfahren(true);
        s1.setSelectWeiteresVerfahren(true);
        s1.setSelectBauvorhaben(false);
        s1.setSelectGrundschule(false);
        s1.setSelectGsNachmittagBetreuung(false);
        s1.setSelectHausFuerKinder(false);
        s1.setSelectHort(false);
        s1.setSelectTagesheim(false);
        s1.setSelectKindergarten(false);
        s1.setSelectKinderkrippe(false);
        s1.setSelectMittelschule(false);
        s1.setSelectNachbarschaftstreff(false);
        Class<?> r1 = entitySearchService.determineRecordClass(s1);
        assertThat(r1, is(AbfrageRecord.class));

        var s2 = new SearchQueryAndSortingModel();
        s2.setSelectBauleitplanverfahren(false);
        s2.setSelectBaugenehmigungsverfahren(false);
        s2.setSelectWeiteresVerfahren(false);
        s2.setSelectBauvorhaben(true);
        s2.setSelectGrundschule(false);
        s2.setSelectGsNachmittagBetreuung(false);
        s2.setSelectHausFuerKinder(false);
        s2.setSelectHort(false);
        s2.setSelectTagesheim(false);
        s2.setSelectKindergarten(false);
        s2.setSelectKinderkrippe(false);
        s2.setSelectMittelschule(false);
        s2.setSelectNachbarschaftstreff(false);
        Class<?> r2 = entitySearchService.determineRecordClass(s2);
        assertThat(r2, is(BauvorhabenRecord.class));

        var s3 = new SearchQueryAndSortingModel();
        s3.setSelectBauleitplanverfahren(false);
        s3.setSelectBaugenehmigungsverfahren(false);
        s3.setSelectWeiteresVerfahren(false);
        s3.setSelectBauvorhaben(false);
        s3.setSelectGrundschule(true);
        s3.setSelectGsNachmittagBetreuung(true);
        s3.setSelectHausFuerKinder(true);
        s3.setSelectHort(true);
        s3.setSelectTagesheim(true);
        s3.setSelectKindergarten(true);
        s3.setSelectKinderkrippe(true);
        s3.setSelectMittelschule(true);
        s3.setSelectNachbarschaftstreff(true);
        Class<?> r3 = entitySearchService.determineRecordClass(s3);
        assertThat(r3, is(InfrastrukturRecord.class));

        var s4 = new SearchQueryAndSortingModel();
        s4.setSelectBauleitplanverfahren(false);
        s4.setSelectBaugenehmigungsverfahren(false);
        s4.setSelectWeiteresVerfahren(false);
        s4.setSelectBauvorhaben(true);
        s4.setSelectGrundschule(true);
        s4.setSelectGsNachmittagBetreuung(false);
        s4.setSelectHausFuerKinder(false);
        s4.setSelectHort(false);
        s4.setSelectTagesheim(false);
        s4.setSelectKindergarten(false);
        s4.setSelectKinderkrippe(false);
        s4.setSelectMittelschule(false);
        s4.setSelectNachbarschaftstreff(false);
        Class<?> r4 = entitySearchService.determineRecordClass(s4);
        assertThat(r4, is(BauvorhabenInfrastruktureinrichtungRecord.class));

        var s5 = new SearchQueryAndSortingModel();
        s5.setSelectBauleitplanverfahren(false);
        s5.setSelectBaugenehmigungsverfahren(false);
        s5.setSelectWeiteresVerfahren(false);
        s5.setSelectBauvorhaben(false);
        s5.setSelectGrundschule(false);
        s5.setSelectGsNachmittagBetreuung(false);
        s5.setSelectHausFuerKinder(false);
        s5.setSelectHort(false);
        s5.setSelectTagesheim(false);
        s5.setSelectKindergarten(false);
        s5.setSelectKinderkrippe(false);
        s5.setSelectMittelschule(false);
        s5.setSelectNachbarschaftstreff(false);
        Class<?> r5 = entitySearchService.determineRecordClass(s5);
        assertThat(r5, is(AllObjectsRecord.class));

        var s6 = new SearchQueryAndSortingModel();
        s6.setSelectBauleitplanverfahren(false);
        s6.setSelectBaugenehmigungsverfahren(false);
        s6.setSelectWeiteresVerfahren(true);
        s6.setSelectBauvorhaben(true);
        s6.setSelectGrundschule(false);
        s6.setSelectGsNachmittagBetreuung(false);
        s6.setSelectHausFuerKinder(false);
        s6.setSelectHort(false);
        s6.setSelectTagesheim(false);
        s6.setSelectKindergarten(false);
        s6.setSelectKinderkrippe(false);
        s6.setSelectMittelschule(false);
        s6.setSelectNachbarschaftstreff(false);
        Class<?> r6 = entitySearchService.determineRecordClass(s6);
        assertThat(r6, is(BauvorhabenAbfrageRecord.class));

        var s7 = new SearchQueryAndSortingModel();
        s7.setSelectBauleitplanverfahren(true);
        s7.setSelectBaugenehmigungsverfahren(false);
        s7.setSelectWeiteresVerfahren(false);
        s7.setSelectBauvorhaben(false);
        s7.setSelectGrundschule(false);
        s7.setSelectGsNachmittagBetreuung(false);
        s7.setSelectHausFuerKinder(false);
        s7.setSelectHort(false);
        s7.setSelectTagesheim(false);
        s7.setSelectKindergarten(false);
        s7.setSelectKinderkrippe(false);
        s7.setSelectMittelschule(true);
        s7.setSelectNachbarschaftstreff(false);
        Class<?> r7 = entitySearchService.determineRecordClass(s7);
        assertThat(r7, is(AbfrageInfrastruktureinrichtungRecord.class));

        var s8 = new SearchQueryAndSortingModel();
        s8.setSelectBauleitplanverfahren(false);
        s8.setSelectBaugenehmigungsverfahren(true);
        s8.setSelectWeiteresVerfahren(false);
        s8.setSelectBauvorhaben(true);
        s8.setSelectGrundschule(false);
        s8.setSelectGsNachmittagBetreuung(false);
        s8.setSelectHausFuerKinder(false);
        s8.setSelectHort(false);
        s8.setSelectTagesheim(false);
        s8.setSelectKindergarten(false);
        s8.setSelectKinderkrippe(true);
        s8.setSelectMittelschule(false);
        s8.setSelectNachbarschaftstreff(false);
        Class<?> r8 = entitySearchService.determineRecordClass(s8);
        assertThat(r8, is(AllObjectsRecord.class));
    }

    @Test
    void determineSortAttributeFristBearbeitungFuerAbfragen() {
        final var model = new SearchQueryAndSortingModel();
        model.setSortBy(SortAttribute.FRIST_BEARBEITUNG);
        final var result = entitySearchService.determineSortAttribute(
            model,
            List.of(Bauleitplanverfahren.class, Baugenehmigungsverfahren.class, WeiteresVerfahren.class)
        );
        assertThat(result, is(SortAttribute.FRIST_BEARBEITUNG));
    }

    @Test
    void determineSortAttributeFristBearbeitungFuerAbfragenMitAnderenEntitaeten() {
        final var model = new SearchQueryAndSortingModel();
        model.setSortBy(SortAttribute.FRIST_BEARBEITUNG);
        final var result = entitySearchService.determineSortAttribute(
            model,
            List.of(Bauleitplanverfahren.class, Bauvorhaben.class)
        );
        assertThat(result, is(SortAttribute.FRIST_BEARBEITUNG));
    }

    @Test
    void determineSortAttributeFristBearbeitungFaelltZurueckOhneAbfragen() {
        final var model = new SearchQueryAndSortingModel();
        model.setSortBy(SortAttribute.FRIST_BEARBEITUNG);
        final var result = entitySearchService.determineSortAttribute(
            model,
            List.of(Bauvorhaben.class, Grundschule.class)
        );
        assertThat(result, is(SortAttribute.LAST_MODIFIED_DATE_TIME));
    }

    @Test
    void determineSortAttributeLaesstAndereAttributeUnveraendert() {
        final var model = new SearchQueryAndSortingModel();
        model.setSortBy(SortAttribute.NAME);
        assertThat(
            entitySearchService.determineSortAttribute(model, List.of(Bauvorhaben.class)),
            is(SortAttribute.NAME)
        );
        model.setSortBy(SortAttribute.CREATED_DATE_TIME);
        assertThat(
            entitySearchService.determineSortAttribute(model, List.of(Bauleitplanverfahren.class)),
            is(SortAttribute.CREATED_DATE_TIME)
        );
    }

    @Test
    void createAdaptedSearchQuerySplitsOnUnderscore() {
        var searchQuery = "_test_fall";
        var result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        // Wird erwarten, dass Underscores (_) als Trennzeichen betrachtet werden und somit nach "test" und "fall" gesucht wird
        assertThat(result, is("test* fall*"));

        searchQuery = "abc_test";
        result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        assertThat(result, is("abc* test*"));
    }

    @Test
    void tokenizeAccordingUnicodeAnnex29HandlesUnderscoreAsSeparatorInAdaptation() {
        var searchQuery = "_leading_test";
        var result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        assertThat(result, is("leading* test*"));

        searchQuery = "trailing_test_";
        result = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch(searchQuery);
        assertThat(result, is("trailing* test*"));
    }

    @Test
    void tokenizeAccordingUnicodeAnnex29_preservesCaseAndSplitsOnUnderscoreAndWhitespace() {
        final List<String> tokens = entitySearchService.tokenizeAccordingUnicodeAnnex29("TeSt_Nord Süd");
        assertThat(tokens.size(), is(3));
        assertThat(tokens.get(0), is("TeSt"));
        assertThat(tokens.get(1), is("Nord"));
        assertThat(tokens.get(2), is("Süd"));
    }

    @Test
    void createAdaptedSearchQueryForSimpleQueryStringSearch_appendsWildcardsAndPreservesCase() {
        final String adapted = entitySearchService.createAdaptedSearchQueryForSimpleQueryStringSearch("TeSt_Nord Süd");
        assertThat(adapted, is("TeSt* Nord* Süd*"));
    }
}
