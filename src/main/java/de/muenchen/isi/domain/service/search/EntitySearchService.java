package de.muenchen.isi.domain.service.search;

import com.ibm.icu.text.BreakIterator;
import de.muenchen.isi.domain.exception.EntityNotFoundException;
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
import de.muenchen.isi.domain.model.search.response.BauvorhabenSearchResultModel;
import de.muenchen.isi.domain.model.search.response.SearchResultModel;
import de.muenchen.isi.domain.model.search.response.SearchResultsModel;
import de.muenchen.isi.domain.service.VerortungGeometrieService;
import de.muenchen.isi.infrastructure.adapter.search.StadtbezirkNummerValueBridge;
import de.muenchen.isi.infrastructure.entity.BaseEntity;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusAbfrage;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import de.muenchen.isi.security.AuthenticationUtils;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.search.engine.search.common.BooleanOperator;
import org.hibernate.search.engine.search.predicate.dsl.SearchPredicateFactory;
import org.hibernate.search.engine.search.predicate.dsl.SimpleBooleanPredicateClausesCollector;
import org.hibernate.search.engine.search.query.SearchResult;
import org.hibernate.search.engine.search.query.dsl.SearchQueryOptionsStep;
import org.hibernate.search.mapper.orm.Search;
import org.hibernate.search.util.common.SearchTimeoutException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EntitySearchService {

    /**
     * Das Indexfeld des Abfragestatus. Es existiert nur im Index der Abfragen.
     */
    static final String INDEX_FIELD_STATUS_ABFRAGE = "statusAbfrage_filter";

    /**
     * Das Indexfeld des Status einer Infrastruktureinrichtung. Es existiert nur im Index der Infrastruktureinrichtungen
     * und ist dort stets gesetzt.
     */
    static final String INDEX_FIELD_STATUS_INFRASTRUKTUREINRICHTUNG = "status_infrastruktureinrichtung_filter";

    /**
     * Die Abfragestatus, in denen ein Nutzer mit ausschließlich der Rolle Anwender eine Abfrage sehen darf.
     */
    static final List<StatusAbfrage> STATUS_ABFRAGE_FUER_ANWENDER = List.of(
        StatusAbfrage.ERLEDIGT_MIT_FACHREFERAT,
        StatusAbfrage.ERLEDIGT_OHNE_FACHREFERAT
    );

    private final SearchPreparationService searchPreparationService;

    private final SearchDomainMapper searchDomainMapper;

    private final VerortungGeometrieService verortungGeometrieService;

    private final AuthenticationUtils authenticationUtils;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Diese Methode führt die paginierte Entitätssuche für die im Methodenparameter gegebenen Informationen durch.
     * <p>
     * Falls beide Parameterattribute {@link SearchQueryAndSortingModel#getPage()} und {@link SearchQueryAndSortingModel#getPageSize()}
     * mit einem Wert versehen sind, wird eine paginierte Suche durchgeführt. Ist mindestens eines der eben genannten
     * Parameterattribute nicht gesetzt, so wird eine nicht paginierte Suche durchgeführt.
     *
     * @param searchQueryAndSortingInformation mit der Suchquery, den Sortier- und Seiteninformationen und den zu durchsuchenden Entitäten.
     * @return die Suchergebnisse in der im Methodenparameter definierten Reihenfolge.Die Suchergebnisse sind paginiert
     * sobald beide Parameterattribute {@link SearchQueryAndSortingModel#getPage()} und {@link SearchQueryAndSortingModel#getPageSize()}
     * gesetzt sind. Ist mindestens eines der eben genannten Parameterattribute nicht gesetzt, so sind die Suchergebnisse nicht paginiert.
     * @throws EntityNotFoundException falls keine zu durchsuchende Entität im Methodenparameter gewählt ist.
     */
    public SearchResultsModel searchForEntities(final SearchQueryAndSortingModel searchQueryAndSortingInformation)
        throws EntityNotFoundException {
        // Ermittlung der suchbaren Entitäten
        final List<Class<? extends BaseEntity>> searchableEntities = searchPreparationService.getSearchableEntities(
            searchQueryAndSortingInformation
        );
        // Ermittlung der suchbaren Attribute je suchbarer Entität
        final var searchableAttributes = searchPreparationService.getNamesOfSearchableAttributes(searchableEntities);

        // Anpassen der Suchquery
        final var adaptedSearchQuery = this.createAdaptedSearchQueryForSimpleQueryStringSearch(
            searchQueryAndSortingInformation.getSearchQuery()
        );

        // Erstellung der zu filternden Attribute
        final var filterAttributeMap = new HashMap<String, List<?>>();

        final var recordClass = determineRecordClass(searchQueryAndSortingInformation);

        this.prepareFilterGemeinsameAttribute(filterAttributeMap, searchQueryAndSortingInformation);
        this.removeFilterAttributesUnknownInSearchScope(filterAttributeMap, searchableEntities);

        // Bei der Einschränkung auf die eigenen Infrastruktureinrichtungen gilt der Filter auf den Abfragestatus
        // ausschließlich für die übrigen Entitäten. Er wird daher in createFilterNurEigeneInfrastruktureinrichtungen
        // statt in createFilterGemeinsameAttribute angewendet.
        final boolean filterNurEigeneInfrastruktureinrichtungen =
            this.isFilterNurEigeneInfrastruktureinrichtungenAnwendbar(
                searchQueryAndSortingInformation,
                searchableEntities
            );
        final List<?> filterStatusAbfrageOhneInfrastruktureinrichtungen = filterNurEigeneInfrastruktureinrichtungen
            ? filterAttributeMap.remove(INDEX_FIELD_STATUS_ABFRAGE)
            : null;

        // Erstellen der Hibernate-Search-Suchquery
        final var searchQueryOptions = Search.session(entityManager)
            .search(searchableEntities)
            .select(f -> f.composite().as(recordClass))
            .where((function, root) -> {
                // Verarbeitung der angepassten Suchquery
                root.add(searchPredicateFactory -> {
                    if (StringUtils.isNotEmpty(adaptedSearchQuery)) {
                        // Suche entsprechend der gegebenen Query.
                        return function
                            // https://docs.jboss.org/hibernate/stable/search/reference/en-US/html_single/#search-dsl-predicate-simple-query-string
                            .simpleQueryString()
                            .fields(searchableAttributes)
                            .matching(adaptedSearchQuery)
                            .defaultOperator(BooleanOperator.AND);
                    } else {
                        // Zurückgeben aller Entitäten.
                        return function.matchAll();
                    }
                });
                this.createFilterGemeinsameAttribute(filterAttributeMap, root, function);
                if (filterNurEigeneInfrastruktureinrichtungen) {
                    this.createFilterNurEigeneInfrastruktureinrichtungen(
                        filterStatusAbfrageOhneInfrastruktureinrichtungen,
                        root,
                        function
                    );
                }
                this.createFilterAbfragenFuerAnwender(searchableEntities, root, function);
                this.createFilterRealisierungVonBis(searchQueryAndSortingInformation, root, function);
                this.createFilterGeplanteWohneinheitenGesamtVonBis(searchQueryAndSortingInformation, root, function);
                this.createFilterGeplanteGeschossflaecheWohnenGesamtVonBis(
                    searchQueryAndSortingInformation,
                    root,
                    function
                );
            })
            // Sortierung der Suchergebnisse.
            // https://docs.jboss.org/hibernate/stable/search/reference/en-US/html_single/#query-sorting
            .sort(function -> {
                final var sortBy = this.determineSortAttribute(searchQueryAndSortingInformation, searchableEntities);
                final var sortOrder = searchQueryAndSortingInformation.getSortOrder();
                if (SortAttribute.NAME.equals(sortBy)) {
                    return function.field("name_sort").order(sortOrder);
                } else if (SortAttribute.CREATED_DATE_TIME.equals(sortBy)) {
                    return function.field("createdDateTime").order(sortOrder);
                } else if (SortAttribute.FRIST_BEARBEITUNG.equals(sortBy)) {
                    return function.field("fristBearbeitung").missing().last().order(sortOrder);
                } else {
                    return function.field("lastModifiedDateTime").order(sortOrder);
                }
            });

        return this.executeSearchQuery(searchQueryAndSortingInformation, searchQueryOptions);
    }

    /**
     * Diese Methode ermittelt das tatsaechlich zu verwendende Sortierattribut.
     * <p>
     * Eine Sortierung nach {@link SortAttribute#FRIST_BEARBEITUNG} ist nur moeglich, sofern Abfragen durchsucht
     * werden, da nur deren Indizes das Attribut {@code fristBearbeitung} enthalten. Andernfalls wird auf
     * {@link SortAttribute#LAST_MODIFIED_DATE_TIME} zurueckgefallen.
     *
     * @param searchQueryAndSortingInformation mit dem angefragten Sortierattribut.
     * @param searchableEntities die zu durchsuchenden Entitaetsklassen.
     * @return das zu verwendende Sortierattribut.
     */
    protected SortAttribute determineSortAttribute(
        final SearchQueryAndSortingModel searchQueryAndSortingInformation,
        final List<Class<? extends BaseEntity>> searchableEntities
    ) {
        final var sortBy = searchQueryAndSortingInformation.getSortBy();
        if (
            SortAttribute.FRIST_BEARBEITUNG.equals(sortBy) &&
            !searchPreparationService.isSortableByFristBearbeitung(searchableEntities)
        ) {
            log.debug(
                "Sortierung nach der Bearbeitungsfrist ist fuer den gewaehlten Suchscope nicht moeglich. " +
                    "Es wird nach dem letzten Bearbeitungszeitpunkt sortiert."
            );
            return SortAttribute.LAST_MODIFIED_DATE_TIME;
        }
        return sortBy;
    }

    /**
     * Diese Methode bereitete die gemeinsamen Filterkriterien vor
     * <p>
     * @param filterAttributeMap Gemeinsame Attribute jeder Entität
     * @param searchQueryAndSortingInformation mit der Suchquery, den Sortier- und Seiteninformationen und den zu durchsuchenden Entitäten.
     */
    protected void prepareFilterGemeinsameAttribute(
        final HashMap<String, List<?>> filterAttributeMap,
        final SearchQueryAndSortingModel searchQueryAndSortingInformation
    ) {
        filterAttributeMap.put(
            "verortung.stadtbezirke.nummer",
            searchQueryAndSortingInformation.getFilterStadtbezirkNummer() != null
                ? searchQueryAndSortingInformation
                      .getFilterStadtbezirkNummer()
                      .stream()
                      .map(StadtbezirkNummerValueBridge::toNormalizedStadtbezirknummer)
                      .filter(Predicate.not(Objects::isNull))
                      .toList()
                : null
        );
        filterAttributeMap.put(
            "verortung.kitaplanungsbereiche.kitaPlbT",
            searchQueryAndSortingInformation.getFilterKitaplanungsbereichKitaPlbT()
        );
        filterAttributeMap.put(
            "verortung.grundschulsprengel.nummer",
            searchQueryAndSortingInformation.getFilterGrundschulsprengelNummer()
        );
        filterAttributeMap.put(
            "verortung.mittelschulsprengel.nummer",
            searchQueryAndSortingInformation.getFilterMittelschulsprengelNummer()
        );
        if (
            searchQueryAndSortingInformation.getFilterSobonRelevant() != null &&
            searchQueryAndSortingInformation.getFilterSobonRelevant() != UncertainBoolean.UNSPECIFIED
        ) {
            filterAttributeMap.put(
                "sobon_relevant_filter",
                List.of(searchQueryAndSortingInformation.getFilterSobonRelevant())
            );
        }
        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getFilterNurEigeneAbfragen())) {
            filterAttributeMap.put("sub", List.of(authenticationUtils.getUserSub()));
        }
        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getFilterNurEigeneVorgaenge())) {
            filterAttributeMap.put(
                BaseEntity.INDEX_FIELD_BEARBEITER_EMAIL,
                List.of(authenticationUtils.getEmail().toLowerCase(Locale.ROOT))
            );
        }
        filterAttributeMap.put(INDEX_FIELD_STATUS_ABFRAGE, searchQueryAndSortingInformation.getFilterStatusAbfrage());
        filterAttributeMap.put("verfahrensstand_filter", searchQueryAndSortingInformation.getFilterVerfahrensstand());
        filterAttributeMap.put(
            INDEX_FIELD_STATUS_INFRASTRUKTUREINRICHTUNG,
            searchQueryAndSortingInformation.getFilterInfrastruktureinrichtungStatus()
        );
    }

    /**
     * Diese Methode entfernt die Filterattribute, welche in keinem Index der zu durchsuchenden Entitäten existieren.
     * <p>
     * Hibernate Search lehnt eine Suche mit einem Feld ab, das in keinem Index des Suchscopes vorhanden ist
     * (HSEARCH000610: Unknown field). Dies tritt z.B. auf, wenn ein Filter auf den Status der Abfrage gesetzt ist,
     * aber ausschließlich Vorhaben und/oder Infrastruktureinrichtungen durchsucht werden. Ein solcher Filter ist für
     * den Suchscope nicht anwendbar und wird daher ignoriert.
     *
     * @param filterAttributeMap die vorbereiteten Filterattribute.
     * @param searchableEntities die zu durchsuchenden Entitätsklassen.
     */
    protected void removeFilterAttributesUnknownInSearchScope(
        final HashMap<String, List<?>> filterAttributeMap,
        final List<Class<? extends BaseEntity>> searchableEntities
    ) {
        filterAttributeMap
            .keySet()
            .removeIf(fieldPath -> {
                final boolean fieldKnown = this.isFieldKnownInSearchScope(fieldPath, searchableEntities);
                if (!fieldKnown) {
                    log.debug("Der Filter {} ist fuer den gewaehlten Suchscope nicht anwendbar.", fieldPath);
                }
                return !fieldKnown;
            });
    }

    /**
     * Diese Methode prüft, ob das Indexfeld in mindestens einem Index der zu durchsuchenden Entitäten existiert.
     *
     * @param fieldPath der absolute Pfad des Indexfelds.
     * @param searchableEntities die zu durchsuchenden Entitätsklassen.
     * @return true, falls das Indexfeld in mindestens einem Index des Suchscopes existiert.
     */
    protected boolean isFieldKnownInSearchScope(
        final String fieldPath,
        final List<Class<? extends BaseEntity>> searchableEntities
    ) {
        final var searchMapping = Search.mapping(entityManager.getEntityManagerFactory());
        return searchableEntities
            .stream()
            .anyMatch(entity ->
                searchMapping.indexedEntity(entity).indexManager().descriptor().field(fieldPath).isPresent()
            );
    }

    /**
     * Diese Methode erweitert die Filterung der Suche um die in jeder Entität vorkommenden Attribute
     * <p>
     * @param filterAttributeMap Gemeinsame Attribute jeder Entität
     * @param root Startknoten für die Suche (WHERE-Clause)
     * @param function Benutzerdefinierte Suchfunktion für die Ausführung
     */
    protected void createFilterGemeinsameAttribute(
        final HashMap<String, List<?>> filterAttributeMap,
        final SimpleBooleanPredicateClausesCollector root,
        final SearchPredicateFactory function
    ) {
        // Filtereinstellungen
        // https://docs.jboss.org/hibernate/search/7.0/reference/en-US/html_single/#search-dsl-predicate-boolean-lambda
        filterAttributeMap.forEach((keyAttribute, valueList) -> {
            if (CollectionUtils.isNotEmpty(valueList)) {
                root.add(
                    function
                        .bool()
                        .filter(b -> {
                            var theBool = b.bool();
                            for (final var value : valueList) {
                                theBool.should(function.match().field(keyAttribute).matching(value));
                            }
                            return theBool;
                        })
                );
            }
        });
    }

    /**
     * Diese Methode prüft, ob die Infrastruktureinrichtungen auf die eigenen eingeschränkt werden.
     * <p>
     * Werden keine Infrastruktureinrichtungen durchsucht, entfällt die Einschränkung, da das Indexfeld des Status
     * einer Infrastruktureinrichtung dann in keinem Index des Suchscopes existiert.
     *
     * @param searchQueryAndSortingInformation mit dem Filter {@code filterNurEigeneInfrastruktureinrichtungen}.
     * @param searchableEntities die zu durchsuchenden Entitätsklassen.
     * @return true, falls die Einschränkung auf die eigenen Infrastruktureinrichtungen anzuwenden ist.
     */
    protected boolean isFilterNurEigeneInfrastruktureinrichtungenAnwendbar(
        final SearchQueryAndSortingModel searchQueryAndSortingInformation,
        final List<Class<? extends BaseEntity>> searchableEntities
    ) {
        return (
            BooleanUtils.isTrue(searchQueryAndSortingInformation.getFilterNurEigeneInfrastruktureinrichtungen()) &&
            this.isFieldKnownInSearchScope(INDEX_FIELD_STATUS_INFRASTRUKTUREINRICHTUNG, searchableEntities)
        );
    }

    /**
     * Diese Methode schränkt die Infrastruktureinrichtungen in den Suchergebnissen auf die ein, welche der Nutzer laut
     * Bearbeitungshistorie erstellt oder bearbeitet hat. Abfragen und Vorhaben bleiben davon unberührt.
     * <p>
     * Der Filter auf den Abfragestatus gilt dabei nicht für die Infrastruktureinrichtungen. So liefert eine Suche
     * sowohl die Abfragen im gewählten Status als auch die eigenen Infrastruktureinrichtungen.
     * <p>
     * Die Infrastruktureinrichtungen werden über das stets gesetzte Indexfeld
     * {@link #INDEX_FIELD_STATUS_INFRASTRUKTUREINRICHTUNG} erkannt.
     *
     * @param filterStatusAbfrage die Abfragestatus, auf welche die übrigen Entitäten eingeschränkt werden, oder
     *                            {@code null} ohne Einschränkung.
     * @param root Startknoten für die Suche (WHERE-Clause)
     * @param function Benutzerdefinierte Suchfunktion für die Ausführung
     */
    protected void createFilterNurEigeneInfrastruktureinrichtungen(
        final List<?> filterStatusAbfrage,
        final SimpleBooleanPredicateClausesCollector root,
        final SearchPredicateFactory function
    ) {
        final var email = authenticationUtils.getEmail().toLowerCase(Locale.ROOT);
        root.add(
            function
                .bool()
                .filter(b -> {
                    var theBool = b.bool();
                    theBool.should(function.match().field(BaseEntity.INDEX_FIELD_BEARBEITER_EMAIL).matching(email));
                    theBool.should(function.not(function.exists().field(INDEX_FIELD_STATUS_INFRASTRUKTUREINRICHTUNG)));
                    return theBool;
                })
        );
        if (CollectionUtils.isNotEmpty(filterStatusAbfrage)) {
            root.add(
                function
                    .bool()
                    .filter(b -> {
                        var theBool = b.bool();
                        for (final var status : filterStatusAbfrage) {
                            theBool.should(function.match().field(INDEX_FIELD_STATUS_ABFRAGE).matching(status));
                        }
                        theBool.should(function.exists().field(INDEX_FIELD_STATUS_INFRASTRUKTUREINRICHTUNG));
                        return theBool;
                    })
            );
        }
    }

    /**
     * Diese Methode schränkt die Abfragen in den Suchergebnissen für Nutzer mit ausschließlich der Rolle Anwender auf
     * die erledigten Abfragen ein, siehe {@link #STATUS_ABFRAGE_FUER_ANWENDER}.
     * <p>
     * Die Einschränkung entspricht der Prüfung beim Laden einer Abfrage im {@code AbfrageService}. Vorhaben und
     * Infrastruktureinrichtungen besitzen keinen Abfragestatus und bleiben daher unverändert in den Suchergebnissen.
     *
     * <p>
     * Werden keine Abfragen durchsucht, existiert das Indexfeld des Abfragestatus in keinem Index des Suchscopes.
     * Die Einschränkung entfällt dann, da Hibernate Search die Suche andernfalls mit HSEARCH000610 ablehnt.
     *
     * @param searchableEntities die zu durchsuchenden Entitätsklassen.
     * @param root Startknoten für die Suche (WHERE-Clause)
     * @param function Benutzerdefinierte Suchfunktion für die Ausführung
     */
    protected void createFilterAbfragenFuerAnwender(
        final List<Class<? extends BaseEntity>> searchableEntities,
        final SimpleBooleanPredicateClausesCollector root,
        final SearchPredicateFactory function
    ) {
        if (
            authenticationUtils.isOnlyRoleAnwender() &&
            this.isFieldKnownInSearchScope(INDEX_FIELD_STATUS_ABFRAGE, searchableEntities)
        ) {
            root.add(
                function
                    .bool()
                    .filter(b -> {
                        var theBool = b.bool();
                        for (final var status : STATUS_ABFRAGE_FUER_ANWENDER) {
                            theBool.should(function.match().field(INDEX_FIELD_STATUS_ABFRAGE).matching(status));
                        }
                        theBool.should(function.not(function.exists().field(INDEX_FIELD_STATUS_ABFRAGE)));
                        return theBool;
                    })
            );
        }
    }

    /**
     * Diese Methode erweitert die Filterung der Suche um die Filterattribute Realisierungsbeginn mit der Bereichsangabe von/bis für Abfragen
     * <p>
     * @param searchQueryAndSortingInformation mit der Suchquery, den Sortier- und Seiteninformationen und den zu durchsuchenden Entitäten.
     * @param root Startknoten für die Suche (WHERE-Clause)
     * @param function Benutzerdefinierte Suchfunktion für die Ausführung
     */
    protected void createFilterRealisierungVonBis(
        final SearchQueryAndSortingModel searchQueryAndSortingInformation,
        final SimpleBooleanPredicateClausesCollector root,
        final SearchPredicateFactory function
    ) {
        // Filter: Bereich für Realisierungsbeginn auf Basis des Abfragevariantenattributs realisierungVon
        // Nutzen von Between da der Filterwert "null" als Infinitybound gehandhabt wird.
        if (
            ObjectUtils.isNotEmpty(searchQueryAndSortingInformation.getFilterRealisierungsbeginnVon()) ||
            ObjectUtils.isNotEmpty(searchQueryAndSortingInformation.getFilterRealisierungsbeginnBis())
        ) {
            root.add(
                function
                    .bool()
                    .must(b -> {
                        var theBool = b.bool();

                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectBauleitplanverfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenBauleitplanverfahren.realisierungVon")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnVon(),
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungBauleitplanverfahren.realisierungVon")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnVon(),
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnBis()
                                    )
                            );
                        }
                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectBaugenehmigungsverfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenBaugenehmigungsverfahren.realisierungVon")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnVon(),
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungBaugenehmigungsverfahren.realisierungVon")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnVon(),
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnBis()
                                    )
                            );
                        }
                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectWeiteresVerfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenWeiteresVerfahren.realisierungVon")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnVon(),
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungWeiteresVerfahren.realisierungVon")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnVon(),
                                        searchQueryAndSortingInformation.getFilterRealisierungsbeginnBis()
                                    )
                            );
                        }
                        return theBool;
                    })
            );
        }
    }

    /**
     * Diese Methode erweitert die Filterung der Suche um die Filterattribute Geplante Wohneinheiten gesamt mit der Bereichsangabe von/bis für Abfragen
     * <p>
     * @param searchQueryAndSortingInformation mit der Suchquery, den Sortier- und Seiteninformationen und den zu durchsuchenden Entitäten.
     * @param root Startknoten für die Suche (WHERE-Clause)
     * @param function Benutzerdefinierte Suchfunktion für die Ausführung
     */
    protected void createFilterGeplanteWohneinheitenGesamtVonBis(
        final SearchQueryAndSortingModel searchQueryAndSortingInformation,
        final SimpleBooleanPredicateClausesCollector root,
        final SearchPredicateFactory function
    ) {
        // Filter: Bereich für geplante Wohneinheiten auf Basis des Abfragevariantenattributs weGesamt
        // Nutzen von Between da der Filterwert "null" als Infinitybound gehandhabt wird.
        if (
            ObjectUtils.isNotEmpty(searchQueryAndSortingInformation.getFilterWeGesamtVon()) ||
            ObjectUtils.isNotEmpty(searchQueryAndSortingInformation.getFilterWeGesamtBis())
        ) {
            root.add(
                function
                    .bool()
                    .must(b -> {
                        var theBool = b.bool();
                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectBauleitplanverfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenBauleitplanverfahren.weGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterWeGesamtVon(),
                                        searchQueryAndSortingInformation.getFilterWeGesamtBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungBauleitplanverfahren.weGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterWeGesamtVon(),
                                        searchQueryAndSortingInformation.getFilterWeGesamtBis()
                                    )
                            );
                        }
                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectBaugenehmigungsverfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenBaugenehmigungsverfahren.weGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterWeGesamtVon(),
                                        searchQueryAndSortingInformation.getFilterWeGesamtBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungBaugenehmigungsverfahren.weGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterWeGesamtVon(),
                                        searchQueryAndSortingInformation.getFilterWeGesamtBis()
                                    )
                            );
                        }
                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectWeiteresVerfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenWeiteresVerfahren.weGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterWeGesamtVon(),
                                        searchQueryAndSortingInformation.getFilterWeGesamtBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungWeiteresVerfahren.weGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterWeGesamtVon(),
                                        searchQueryAndSortingInformation.getFilterWeGesamtBis()
                                    )
                            );
                        }
                        return theBool;
                    })
            );
        }
    }

    /**
     * Diese Methode erweitert die Filterung der Suche um die Filterattribute geplante Geschossfläche Wohnen mit der Bereichsangabe von/bis für Abfragen
     * <p>
     * @param searchQueryAndSortingInformation mit der Suchquery, den Sortier- und Seiteninformationen und den zu durchsuchenden Entitäten.
     * @param root Startknoten für die Suche (WHERE-Clause)
     * @param function Benutzerdefinierte Suchfunktion für die Ausführung
     */
    protected void createFilterGeplanteGeschossflaecheWohnenGesamtVonBis(
        final SearchQueryAndSortingModel searchQueryAndSortingInformation,
        final SimpleBooleanPredicateClausesCollector root,
        final SearchPredicateFactory function
    ) {
        // Filter: Bereich für geplante Geschossfläche Wohnen auf Basis des Abfragevariantenattributs gfWohnenGesamt
        // Nutzen von Between da der Filterwert "null" als Infinitybound gehandhabt wird.
        if (
            ObjectUtils.isNotEmpty(searchQueryAndSortingInformation.getFilterGfWohnenGeplantVon()) ||
            ObjectUtils.isNotEmpty(searchQueryAndSortingInformation.getFilterGfWohnenGeplantBis())
        ) {
            root.add(
                function
                    .bool()
                    .must(b -> {
                        var theBool = b.bool();
                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectBauleitplanverfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenBauleitplanverfahren.gfWohnenGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantVon(),
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungBauleitplanverfahren.gfWohnenGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantVon(),
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantBis()
                                    )
                            );
                        }
                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectBaugenehmigungsverfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenBaugenehmigungsverfahren.gfWohnenGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantVon(),
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungBaugenehmigungsverfahren.gfWohnenGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantVon(),
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantBis()
                                    )
                            );
                        }
                        if (BooleanUtils.isTrue(searchQueryAndSortingInformation.getSelectWeiteresVerfahren())) {
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenWeiteresVerfahren.gfWohnenGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantVon(),
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantBis()
                                    )
                            );
                            theBool.should(
                                function
                                    .range()
                                    .field("abfragevariantenSachbearbeitungWeiteresVerfahren.gfWohnenGesamt")
                                    .between(
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantVon(),
                                        searchQueryAndSortingInformation.getFilterGfWohnenGeplantBis()
                                    )
                            );
                        }
                        return theBool;
                    })
            );
        }
    }

    /**
     * Diese Methode führt eine Suche aus
     * <p>
     * @param searchQueryAndSortingInformation mit der Suchquery, den Sortier- und Seiteninformationen und den zu durchsuchenden Entitäten.
     * @param searchQueryOptions Suchoptionen für die Suche
     */
    protected SearchResultsModel executeSearchQuery(
        final SearchQueryAndSortingModel searchQueryAndSortingInformation,
        final SearchQueryOptionsStep searchQueryOptions
    ) {
        final Integer paginationOffset = calculateOffsetOrNullIfNoPaginationRequired(searchQueryAndSortingInformation);
        try {
            // Ausführen einer paginierten oder nicht-paginierten Suche.
            final SearchResult<?> searchResult = ObjectUtils.isNotEmpty(paginationOffset)
                ? searchQueryOptions.fetch(paginationOffset, searchQueryAndSortingInformation.getPageSize())
                : searchQueryOptions.fetchAll();

            final var results = searchResult
                .hits()
                .stream()
                .map(searchDomainMapper::mapProjectionRecordToSearchResultModel)
                .collect(Collectors.toList());
            fillUmgriffe(results);

            final var model = new SearchResultsModel();
            model.setSearchResults(results);

            if (searchQueryAndSortingInformation.getPageSize() != null && paginationOffset != null) {
                final long numberOfTotalHits = searchResult.total().hitCount();
                final var numberOfPages = calculateNumberOfPages(
                    numberOfTotalHits,
                    searchQueryAndSortingInformation.getPageSize()
                );
                model.setNumberOfPages(numberOfPages);
                model.setPage(Math.min(searchQueryAndSortingInformation.getPage(), numberOfPages));
            }
            return model;
        } catch (SearchTimeoutException exception) {
            log.error(
                "EntitySearchService.executeSearchQuery(), exception: {}, paginationOffset: {}, pageSize: {}",
                exception.getMessage(),
                paginationOffset,
                searchQueryAndSortingInformation.getPageSize()
            );
            throw exception;
        }
    }

    /**
     * Diese Methode passt die im Parameter gegebene Suchquery an,
     * um diese bei der Simple-Query-String-Suche verwenden zu können.
     *
     * @param searchQuery zum anpassen.
     * @return die für die Simple-Query-String-Suche angepasste Suchquery.
     */
    protected String createAdaptedSearchQueryForSimpleQueryStringSearch(final String searchQuery) {
        final var splittedSearchQuery = this.tokenizeAccordingUnicodeAnnex29(StringUtils.trimToEmpty(searchQuery));
        final var adaptedSearchQuery = splittedSearchQuery
            .stream()
            .map(searchQueryArtifact -> searchQueryArtifact + "*")
            .collect(Collectors.joining(StringUtils.SPACE));
        log.debug("Die erstellte Suchquery: {}", adaptedSearchQuery);
        return adaptedSearchQuery;
    }

    /**
     * Diese Methode ermittelt für den im Parameter gegebenen String die Wörter entsprechend Unicode® Standard Annex #29.
     * <p>
     * https://unicode.org/reports/tr29/
     *
     * @param searchQuery zur Ermittlung der Wörter
     * @return die Wörter ermittelt aus dem im Parameter gegebenen String.
     */
    protected List<String> tokenizeAccordingUnicodeAnnex29(final String searchQuery) {
        // Normalize input using the shared normalizer (keeps normalization logic in one place).
        final var normalized = normalizeForTokenization(searchQuery);

        final var words = new ArrayList<String>();
        final var breakIterator = BreakIterator.getWordInstance();
        breakIterator.setText(normalized);
        int start = breakIterator.first();
        for (int end = breakIterator.next(); end != BreakIterator.DONE; start = end, end = breakIterator.next()) {
            if (breakIterator.getRuleStatus() != BreakIterator.WORD_NONE) {
                var token = normalized.substring(start, end);
                words.add(token);
            }
        }
        return words;
    }

    /**
     * Die Methode berechnet den Offset für die paginierte Suche.
     *
     * @param searchQueryAndSortingModel zur Ermittlung des Offset.
     * @return ermittelt den Offset oder gibt null zurück, falls keine Offsetberechnung möglich ist.
     */
    protected Integer calculateOffsetOrNullIfNoPaginationRequired(
        final SearchQueryAndSortingModel searchQueryAndSortingModel
    ) {
        final var page = searchQueryAndSortingModel.getPage();
        final var pageSize = searchQueryAndSortingModel.getPageSize();
        final Integer offset;
        if (ObjectUtils.isNotEmpty(page) && ObjectUtils.isNotEmpty(pageSize)) {
            offset = (page - 1) * pageSize;
        } else {
            offset = null;
        }
        return offset;
    }

    protected Long calculateNumberOfPages(final long numberOfTotalHits, final int pageSize) {
        final long numberOfPages;
        if (numberOfTotalHits % pageSize == 0) {
            numberOfPages = numberOfTotalHits / pageSize;
        } else {
            numberOfPages = numberOfTotalHits / pageSize + 1;
        }
        return numberOfPages;
    }

    protected Class<?> determineRecordClass(SearchQueryAndSortingModel s) {
        boolean anyInfrastruktureinrichtung =
            s.getSelectGrundschule() ||
            s.getSelectGsNachmittagBetreuung() ||
            s.getSelectHausFuerKinder() ||
            s.getSelectKindergarten() ||
            s.getSelectKinderkrippe() ||
            s.getSelectMittelschule() ||
            s.getSelectNachbarschaftstreff();

        boolean anyAbfrage =
            s.getSelectBauleitplanverfahren() ||
            s.getSelectBaugenehmigungsverfahren() ||
            s.getSelectWeiteresVerfahren();

        boolean anyBauvorhaben = s.getSelectBauvorhaben();

        // --- reine Einzelauswahlen ---
        if (anyAbfrage && !anyBauvorhaben && !anyInfrastruktureinrichtung) return AbfrageRecord.class;
        if (anyBauvorhaben && !anyAbfrage && !anyInfrastruktureinrichtung) return BauvorhabenRecord.class;
        if (anyInfrastruktureinrichtung && !anyBauvorhaben && !anyAbfrage) return InfrastrukturRecord.class;

        // --- Kombis (2er-Schnittmengen) ---
        if (
            anyBauvorhaben && anyInfrastruktureinrichtung && !anyAbfrage
        ) return BauvorhabenInfrastruktureinrichtungRecord.class;
        if (anyBauvorhaben && anyAbfrage && !anyInfrastruktureinrichtung) return BauvorhabenAbfrageRecord.class;
        if (
            !anyBauvorhaben && anyAbfrage && anyInfrastruktureinrichtung
        ) return AbfrageInfrastruktureinrichtungRecord.class;

        // --- alles andere (z. B. alle drei, oder gar nichts explizit) ---
        return AllObjectsRecord.class;
    }

    /**
     * Dient zur Normalisierung von benutzerseitigen Suchanfragen vor der Tokenisierung
     * und Anpassung an das Simple Query String-Format.
     *
     * HINWEIS: Die hier durchgeführte Normalisierung muss mit der Konfiguration des Analyzers
     * auf in de.muenchen.isi.configuration.search.ElasticsearchAnalysisConfig übereinstimmen.
     * Insbesondere gilt: Wenn Unterstriche im Analyzer als Token-Trenner behandelt werden,
     * muss der Normalizer Unterstriche auch auf der Query-Seite auftrennen (oder umgekehrt).
     * Beide Konfigurationen müssen synchron gehalten werden.
     * Normalisiert die Eingabezeichenkette für die Tokenisierung:
     *
     * - wandelt null in einen leeren String um
     * - ersetzt Unterstriche durch Leerzeichen, damit sie als Trenner behandelt werden
     * - entfernt führende und nachfolgende Leerzeichen
     *
     * @param input rohe Benutzereingabe
     * @return normalisierter String, bereit zur Tokenisierung
     **/
    private static String normalizeForTokenization(final String input) {
        if (input == null) {
            return "";
        }
        return input.replace('_', ' ').trim();
    }

    /**
     * Der Suchindex enthält keine Polygone. Die Umgriffe für die Karte werden pro Suche gesammelt nachgeladen.
     */
    private void fillUmgriffe(final List<SearchResultModel> results) {
        final var bauvorhaben = results
            .stream()
            .filter(BauvorhabenSearchResultModel.class::isInstance)
            .map(BauvorhabenSearchResultModel.class::cast)
            .toList();
        final var umgriffe = verortungGeometrieService.findUmgriffe(
            bauvorhaben.stream().map(BauvorhabenSearchResultModel::getId).toList()
        );
        bauvorhaben.forEach(hit -> hit.setUmgriff(umgriffe.get(hit.getId())));
    }
}
