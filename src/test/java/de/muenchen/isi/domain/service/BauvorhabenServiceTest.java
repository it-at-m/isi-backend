package de.muenchen.isi.domain.service;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.muenchen.isi.domain.exception.AbfrageStatusNotAllowedException;
import de.muenchen.isi.domain.exception.BauvorhabenNotReferencedException;
import de.muenchen.isi.domain.exception.CalculationException;
import de.muenchen.isi.domain.exception.EntityIsReferencedException;
import de.muenchen.isi.domain.exception.EntityNotFoundException;
import de.muenchen.isi.domain.exception.FileHandlingFailedException;
import de.muenchen.isi.domain.exception.OptimisticLockingException;
import de.muenchen.isi.domain.exception.ReportingException;
import de.muenchen.isi.domain.exception.UniqueViolationException;
import de.muenchen.isi.domain.exception.UserRoleNotAllowedException;
import de.muenchen.isi.domain.mapper.AdresseDomainMapperImpl;
import de.muenchen.isi.domain.mapper.BauvorhabenDomainMapper;
import de.muenchen.isi.domain.mapper.BauvorhabenDomainMapperImpl;
import de.muenchen.isi.domain.mapper.DokumentDomainMapperImpl;
import de.muenchen.isi.domain.mapper.KoordinatenDomainMapperImpl;
import de.muenchen.isi.domain.mapper.SearchDomainMapper;
import de.muenchen.isi.domain.mapper.SearchDomainMapperImpl;
import de.muenchen.isi.domain.mapper.VerortungDomainMapperImpl;
import de.muenchen.isi.domain.model.AbfrageModel;
import de.muenchen.isi.domain.model.BauleitplanverfahrenModel;
import de.muenchen.isi.domain.model.BauvorhabenModel;
import de.muenchen.isi.domain.model.common.BearbeitungshistorieModel;
import de.muenchen.isi.domain.model.common.StadtbezirkModel;
import de.muenchen.isi.domain.model.common.VerortungMultiPolygonModel;
import de.muenchen.isi.domain.model.enums.SearchResultType;
import de.muenchen.isi.domain.model.search.response.AbfrageSearchResultModel;
import de.muenchen.isi.domain.model.search.response.InfrastruktureinrichtungSearchResultModel;
import de.muenchen.isi.domain.service.common.BearbeitungshistorieService;
import de.muenchen.isi.domain.service.etlInterface.EtlInterfaceService;
import de.muenchen.isi.domain.service.filehandling.DokumentService;
import de.muenchen.isi.infrastructure.entity.Abfrage;
import de.muenchen.isi.infrastructure.entity.AbfragevarianteBauleitplanverfahren;
import de.muenchen.isi.infrastructure.entity.Baugenehmigungsverfahren;
import de.muenchen.isi.infrastructure.entity.Bauleitplanverfahren;
import de.muenchen.isi.infrastructure.entity.Bauvorhaben;
import de.muenchen.isi.infrastructure.entity.common.Bearbeitungshistorie;
import de.muenchen.isi.infrastructure.entity.common.GlobalCounter;
import de.muenchen.isi.infrastructure.entity.common.Stadtbezirk;
import de.muenchen.isi.infrastructure.entity.common.VerortungMultiPolygon;
import de.muenchen.isi.infrastructure.entity.enums.BearbeitungsArt;
import de.muenchen.isi.infrastructure.entity.enums.CounterType;
import de.muenchen.isi.infrastructure.entity.enums.lookup.ArtAbfrage;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusAbfrage;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusInfrastruktureinrichtung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Verfahrensstand;
import de.muenchen.isi.infrastructure.entity.enums.lookup.WesentlicheRechtsgrundlage;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Infrastruktureinrichtung;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Kindergarten;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Kinderkrippe;
import de.muenchen.isi.infrastructure.repository.AbfrageRepository;
import de.muenchen.isi.infrastructure.repository.AbfragevarianteRepository;
import de.muenchen.isi.infrastructure.repository.BauvorhabenRepository;
import de.muenchen.isi.infrastructure.repository.InfrastruktureinrichtungRepository;
import de.muenchen.isi.infrastructure.repository.common.GlobalCounterRepository;
import de.muenchen.isi.infrastructure.repository.common.KommentarRepository;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class BauvorhabenServiceTest {

    private final BauvorhabenDomainMapper bauvorhabenDomainMapper = new BauvorhabenDomainMapperImpl(
        new DokumentDomainMapperImpl(),
        new VerortungDomainMapperImpl(new KoordinatenDomainMapperImpl()),
        new AdresseDomainMapperImpl(new KoordinatenDomainMapperImpl())
    );

    private final SearchDomainMapper searchDomainMapper = new SearchDomainMapperImpl();

    private BauvorhabenService bauvorhabenService;

    @Mock
    private VerortungGeometrieService verortungGeometrieService;

    @Mock
    private AbfrageService abfrageService;

    @Mock
    private BauvorhabenRepository bauvorhabenRepository;

    @Mock
    private AbfrageRepository abfrageRepository;

    @Mock
    private InfrastruktureinrichtungRepository infrastruktureinrichtungRepository;

    @Mock
    private AbfragevarianteRepository abfragevarianteRepository;

    @Mock
    private GlobalCounterRepository globalCounterRepository;

    @Mock
    private DokumentService dokumentService;

    @Mock
    private KommentarRepository kommentarRepository;

    @Mock
    private EtlInterfaceService etlInterfaceService;

    @Mock
    private BearbeitungshistorieService bearbeitungshistorieService;

    @BeforeEach
    public void beforeEach() throws IllegalAccessException, NoSuchFieldException {
        Field field = bauvorhabenDomainMapper.getClass().getSuperclass().getDeclaredField("abfragevarianteRepository");
        field.setAccessible(true);
        field.set(bauvorhabenDomainMapper, abfragevarianteRepository);
        this.bauvorhabenService = new BauvorhabenService(
            this.bauvorhabenDomainMapper,
            this.searchDomainMapper,
            this.bauvorhabenRepository,
            this.abfrageRepository,
            this.abfragevarianteRepository,
            this.infrastruktureinrichtungRepository,
            this.globalCounterRepository,
            this.abfrageService,
            this.dokumentService,
            this.kommentarRepository,
            this.etlInterfaceService,
            this.bearbeitungshistorieService,
            this.verortungGeometrieService
        );

        Mockito.reset(
            this.bauvorhabenRepository,
            this.abfrageRepository,
            this.infrastruktureinrichtungRepository,
            this.abfragevarianteRepository,
            this.globalCounterRepository,
            this.dokumentService,
            this.abfrageService,
            this.kommentarRepository,
            this.etlInterfaceService,
            this.bearbeitungshistorieService
        );
    }

    @Test
    void saveBauvorhabenUebernimmtFortgeschriebeneBearbeitungshistorie()
        throws
            OptimisticLockingException,
            EntityNotFoundException,
            EntityIsReferencedException,
            UserRoleNotAllowedException,
            ReportingException
    {
        final BauvorhabenModel bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setId(UUID.randomUUID());
        bauvorhaben.setBauvorhabenNummer("1");
        // Eine vom Client mitgeschickte Historie darf die gespeicherte nicht ersetzen.
        bauvorhaben.getBearbeitungshistorie().add(new BearbeitungshistorieModel());
        final Bearbeitungshistorie eintrag = new Bearbeitungshistorie();
        eintrag.setArt(BearbeitungsArt.AKTUALISIERT);
        Mockito.when(
            this.bearbeitungshistorieService.fortschreiben(Mockito.eq(bauvorhaben.getId()), Mockito.any())
        ).thenReturn(List.of(eintrag));
        Mockito.when(this.bauvorhabenRepository.saveAndFlush(Mockito.any(Bauvorhaben.class))).thenAnswer(invocation ->
            invocation.getArgument(0)
        );

        final BauvorhabenModel result = this.bauvorhabenService.saveBauvorhaben(bauvorhaben, null);

        assertThat(result.getBearbeitungshistorie().size(), is(1));
        assertThat(result.getBearbeitungshistorie().get(0).getArt(), is(BearbeitungsArt.AKTUALISIERT));
    }

    @Test
    void getReferencedAbfragenElements() {
        var bauvorhabenId = UUID.randomUUID();
        Bauvorhaben bauvorhaben = new Bauvorhaben();
        bauvorhaben.setBauvorhabenNummer("12345");
        bauvorhaben.setGrundstuecksgroesse(BigDecimal.valueOf(1));
        bauvorhaben.setNameVorhaben("Name");
        bauvorhaben.setWesentlicheRechtsgrundlage(List.of(WesentlicheRechtsgrundlage.AUSSENBEREICH));
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        bauvorhaben.setVerfahrensstand(Verfahrensstand.FREIE_EINGABE);
        bauvorhaben.setId(bauvorhabenId);

        final Bauleitplanverfahren abfrage1 = new Bauleitplanverfahren();
        abfrage1.setId(UUID.randomUUID());
        abfrage1.setName("NameAbfrage1");
        abfrage1.setStatusAbfrage(StatusAbfrage.UEBERMITTELT_ZUR_BEARBEITUNG);
        abfrage1.setFristBearbeitung(LocalDate.of(2022, 11, 1));
        abfrage1.setBauvorhaben(bauvorhaben);

        final Bauleitplanverfahren abfrage2 = new Bauleitplanverfahren();
        abfrage2.setId(UUID.randomUUID());
        abfrage2.setName("NameAbfrage2");
        abfrage2.setStatusAbfrage(StatusAbfrage.ANGELEGT);
        abfrage2.setFristBearbeitung(LocalDate.of(2022, 9, 1));
        abfrage2.setBauvorhaben(bauvorhaben);

        final Baugenehmigungsverfahren abfrage3 = new Baugenehmigungsverfahren();
        abfrage3.setId(UUID.randomUUID());
        abfrage3.setName("NameAbfrage3");
        abfrage3.setStatusAbfrage(StatusAbfrage.UEBERMITTELT_ZUR_BEARBEITUNG);
        abfrage3.setFristBearbeitung(LocalDate.of(2022, 12, 1));
        abfrage3.setBauvorhaben(bauvorhaben);

        final Stream<Abfrage> listAbfrage = Stream.of(abfrage1, abfrage2, abfrage3);

        final List<AbfrageSearchResultModel> expectedAbfrageList = new ArrayList<>();

        var abfrageListElementModel1 = new AbfrageSearchResultModel();
        abfrageListElementModel1.setType(SearchResultType.ABFRAGE);
        abfrageListElementModel1.setArtAbfrage(ArtAbfrage.BAULEITPLANVERFAHREN);
        abfrageListElementModel1.setId(abfrage1.getId());
        abfrageListElementModel1.setName(abfrage1.getName());
        abfrageListElementModel1.setStatusAbfrage(abfrage1.getStatusAbfrage());
        abfrageListElementModel1.setFristBearbeitung(abfrage1.getFristBearbeitung());
        abfrageListElementModel1.setType(SearchResultType.ABFRAGE);
        abfrageListElementModel1.setBauvorhaben(bauvorhabenId);
        expectedAbfrageList.add(abfrageListElementModel1);

        var abfrageListElementModel2 = new AbfrageSearchResultModel();
        abfrageListElementModel2.setType(SearchResultType.ABFRAGE);
        abfrageListElementModel2.setArtAbfrage(ArtAbfrage.BAULEITPLANVERFAHREN);
        abfrageListElementModel2.setId(abfrage2.getId());
        abfrageListElementModel2.setName(abfrage2.getName());
        abfrageListElementModel2.setStatusAbfrage(abfrage2.getStatusAbfrage());
        abfrageListElementModel2.setFristBearbeitung(abfrage2.getFristBearbeitung());
        abfrageListElementModel2.setType(SearchResultType.ABFRAGE);
        abfrageListElementModel2.setBauvorhaben(bauvorhabenId);
        expectedAbfrageList.add(abfrageListElementModel2);

        var abfrageListElementModel3 = new AbfrageSearchResultModel();
        abfrageListElementModel3.setType(SearchResultType.ABFRAGE);
        abfrageListElementModel3.setArtAbfrage(ArtAbfrage.BAUGENEHMIGUNGSVERFAHREN);
        abfrageListElementModel3.setId(abfrage3.getId());
        abfrageListElementModel3.setName(abfrage3.getName());
        abfrageListElementModel3.setStatusAbfrage(abfrage3.getStatusAbfrage());
        abfrageListElementModel3.setFristBearbeitung(abfrage3.getFristBearbeitung());
        abfrageListElementModel3.setType(SearchResultType.ABFRAGE);
        abfrageListElementModel3.setBauvorhaben(bauvorhabenId);
        expectedAbfrageList.add(abfrageListElementModel3);

        Mockito.when(this.abfrageRepository.findAllByBauvorhabenIdOrderByCreatedDateTimeDesc(bauvorhabenId)).thenReturn(
            listAbfrage
        );

        List<AbfrageSearchResultModel> abfrageResult = this.bauvorhabenService.getReferencedAbfrage(bauvorhabenId);

        assertThat(expectedAbfrageList, is(abfrageResult));

        Mockito.verify(this.abfrageRepository, Mockito.times(1)).findAllByBauvorhabenIdOrderByCreatedDateTimeDesc(
            bauvorhabenId
        );
    }

    @Test
    void getReferencedInfrastruktureinrichtungElements() {
        var bauvorhabenId = UUID.randomUUID();
        Bauvorhaben bauvorhaben = new Bauvorhaben();
        bauvorhaben.setBauvorhabenNummer("12345");
        bauvorhaben.setGrundstuecksgroesse(BigDecimal.valueOf(1));
        bauvorhaben.setNameVorhaben("Name");
        bauvorhaben.setWesentlicheRechtsgrundlage(List.of(WesentlicheRechtsgrundlage.EINFACHER_BEBAUUNGSPLAN));
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        bauvorhaben.setVerfahrensstand(Verfahrensstand.RAHMENPLANUNG);
        bauvorhaben.setId(bauvorhabenId);

        final Kinderkrippe kinderkrippe1 = new Kinderkrippe();
        kinderkrippe1.setNameEinrichtung("A");
        kinderkrippe1.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        kinderkrippe1.setGesamtplaetzeNachBE(10);
        kinderkrippe1.setKinderkrippenplaetzeNachBE(8);
        kinderkrippe1.setSollBelegungKinderkrippenplaetzeKePlus(10);
        kinderkrippe1.setSollBelegungKinderkrippenplaetze(20);
        kinderkrippe1.setBauvorhaben(bauvorhaben);

        final Kinderkrippe kinderkrippe2 = new Kinderkrippe();
        kinderkrippe2.setNameEinrichtung("B");
        kinderkrippe2.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        kinderkrippe2.setSobonRelevant(UncertainBoolean.TRUE);
        kinderkrippe2.setIntegrationseinrichtung(true);
        kinderkrippe2.setIntegrationsplaetzeKinderkrippeKePlus(10);
        kinderkrippe2.setIntegrationsplaetzeKinderkrippe(20);
        kinderkrippe2.setBelegungIntegrationsplaetzeKinderkrippe(15);
        kinderkrippe2.setUeberregionaleKinderkrippenplaetze(5);
        kinderkrippe2.setBauvorhaben(bauvorhaben);

        final Kindergarten kindergarten1 = new Kindergarten();
        kindergarten1.setNameEinrichtung("A");
        kindergarten1.setStatus(StatusInfrastruktureinrichtung.BESTAND);

        kindergarten1.setGesamtplaetzeNachBE(10);
        kindergarten1.setKindergartenplaetzeNachBE(8);
        kindergarten1.setSollBelegungKindergartenplaetze(20);
        kindergarten1.setBauvorhaben(bauvorhaben);

        final Kindergarten kindergarten2 = new Kindergarten();
        kindergarten2.setNameEinrichtung("B");
        kindergarten2.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        kindergarten2.setSobonRelevant(UncertainBoolean.FALSE);
        kindergarten2.setIntegrationseinrichtung(false);
        kindergarten2.setIntegrationsplaetzeKindergartenKePlus(10);
        kindergarten2.setIntegrationsplaetzeKindergarten(20);
        kindergarten2.setBelegungIntegrationsplaetzeKindergarten(15);
        kindergarten2.setUeberregionaleKindergartenplaetze(5);
        kindergarten2.setBauvorhaben(bauvorhaben);

        final Stream<Infrastruktureinrichtung> listInfrastruktureinrichtung = Stream.of(
            kinderkrippe1,
            kinderkrippe2,
            kindergarten1,
            kindergarten2
        );

        final List<AbfrageSearchResultModel> expectedAbfrageList = new ArrayList<>();

        final List<InfrastruktureinrichtungSearchResultModel> expectedInfrastruktureinrichtungList = new ArrayList<>();

        var kinderkrippeListElementModel1 = new InfrastruktureinrichtungSearchResultModel();
        kinderkrippeListElementModel1.setType(SearchResultType.INFRASTRUKTUREINRICHTUNG);
        kinderkrippeListElementModel1.setId(kinderkrippe1.getId());
        kinderkrippeListElementModel1.setNameEinrichtung(kinderkrippe1.getNameEinrichtung());
        kinderkrippeListElementModel1.setInfrastruktureinrichtungTyp(kinderkrippe1.getInfrastruktureinrichtungTyp());
        kinderkrippeListElementModel1.setZugehoerigesBauvorhaben(bauvorhaben.getNameVorhaben());
        kinderkrippeListElementModel1.setStatus(kinderkrippe1.getStatus());
        expectedInfrastruktureinrichtungList.add(kinderkrippeListElementModel1);

        var kinderkrippeListElementModel2 = new InfrastruktureinrichtungSearchResultModel();
        kinderkrippeListElementModel2.setType(SearchResultType.INFRASTRUKTUREINRICHTUNG);
        kinderkrippeListElementModel2.setId(kinderkrippe2.getId());
        kinderkrippeListElementModel2.setNameEinrichtung(kinderkrippe2.getNameEinrichtung());
        kinderkrippeListElementModel2.setInfrastruktureinrichtungTyp(kinderkrippe2.getInfrastruktureinrichtungTyp());
        kinderkrippeListElementModel2.setZugehoerigesBauvorhaben(bauvorhaben.getNameVorhaben());
        kinderkrippeListElementModel2.setStatus(kinderkrippe2.getStatus());
        expectedInfrastruktureinrichtungList.add(kinderkrippeListElementModel2);

        var kindergartenListElementModel1 = new InfrastruktureinrichtungSearchResultModel();
        kindergartenListElementModel1.setType(SearchResultType.INFRASTRUKTUREINRICHTUNG);
        kindergartenListElementModel1.setId(kindergarten1.getId());
        kindergartenListElementModel1.setNameEinrichtung(kindergarten1.getNameEinrichtung());
        kindergartenListElementModel1.setInfrastruktureinrichtungTyp(kindergarten1.getInfrastruktureinrichtungTyp());
        kindergartenListElementModel1.setZugehoerigesBauvorhaben(bauvorhaben.getNameVorhaben());
        kindergartenListElementModel1.setStatus(kindergarten1.getStatus());
        expectedInfrastruktureinrichtungList.add(kindergartenListElementModel1);

        var kindergartenListElementModel2 = new InfrastruktureinrichtungSearchResultModel();
        kindergartenListElementModel2.setType(SearchResultType.INFRASTRUKTUREINRICHTUNG);
        kindergartenListElementModel2.setId(kindergarten2.getId());
        kindergartenListElementModel2.setNameEinrichtung(kindergarten2.getNameEinrichtung());
        kindergartenListElementModel2.setInfrastruktureinrichtungTyp(kindergarten2.getInfrastruktureinrichtungTyp());
        kindergartenListElementModel2.setZugehoerigesBauvorhaben(bauvorhaben.getNameVorhaben());
        kindergartenListElementModel2.setStatus(kindergarten2.getStatus());
        expectedInfrastruktureinrichtungList.add(kindergartenListElementModel2);

        Mockito.when(this.infrastruktureinrichtungRepository.findAllByBauvorhabenId(bauvorhabenId)).thenReturn(
            listInfrastruktureinrichtung
        );

        List<InfrastruktureinrichtungSearchResultModel> infraResult =
            this.bauvorhabenService.getReferencedInfrastruktureinrichtungen(bauvorhabenId);

        assertThat(expectedInfrastruktureinrichtungList, is(infraResult));

        Mockito.verify(this.infrastruktureinrichtungRepository, Mockito.times(1)).findAllByBauvorhabenId(bauvorhabenId);
    }

    @Test
    void getBauvorhabenByIdTest() throws EntityNotFoundException {
        final UUID id = UUID.randomUUID();

        Mockito.when(this.bauvorhabenRepository.findById(id)).thenReturn(Optional.of(new Bauvorhaben()));
        Mockito.when(this.bauvorhabenRepository.existsById(id)).thenReturn(true);
        Mockito.when(this.bauvorhabenRepository.getReferenceById(id)).thenReturn(new Bauvorhaben());
        final BauvorhabenModel result = this.bauvorhabenService.getBauvorhabenById(id);
        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).findById(id);
        Mockito.reset(this.bauvorhabenRepository);

        Mockito.when(this.bauvorhabenRepository.findById(id)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> this.bauvorhabenService.getBauvorhabenById(id));
        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).findById(id);
    }

    @Test
    void saveBauvorhabenTest()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            EntityIsReferencedException,
            UserRoleNotAllowedException,
            ReportingException
    {
        final BauvorhabenModel bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setId(null);

        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        bauvorhabenEntity.setId(bauvorhaben.getId());

        final Bauvorhaben saveResult = new Bauvorhaben();
        saveResult.setId(UUID.randomUUID());

        Mockito.when(this.bauvorhabenRepository.saveAndFlush(bauvorhabenEntity)).thenReturn(saveResult);

        final BauvorhabenModel result = this.bauvorhabenService.saveBauvorhaben(bauvorhaben, null);

        final BauvorhabenModel expected = new BauvorhabenModel();
        expected.setId(saveResult.getId());

        assertThat(result, is(expected));

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).saveAndFlush(bauvorhabenEntity);

        Mockito.verify(this.etlInterfaceService, Mockito.times(1)).etlInterfaceTriggerBauvorhabenJob(expected.getId());
    }

    @Test
    void saveBauvorhabenBauvorhabennummerTest()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            EntityIsReferencedException,
            UserRoleNotAllowedException,
            ReportingException
    {
        // BauvorhabenModel
        final BauvorhabenModel bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setId(null);

        final StadtbezirkModel sb_08 = new StadtbezirkModel();
        sb_08.setNummer("08");
        sb_08.setName("Stadtbezirk 8");

        final StadtbezirkModel sb_20 = new StadtbezirkModel();
        sb_20.setNummer("20");
        sb_20.setName("Stadtbezirk 20");

        final VerortungMultiPolygonModel verortung = new VerortungMultiPolygonModel();
        verortung.setStadtbezirke(Stream.of(sb_20, sb_08).collect(Collectors.toSet()));

        bauvorhaben.setVerortung(verortung);

        // Bauvorhaben Entity
        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        bauvorhabenEntity.setId(bauvorhaben.getId());

        final Stadtbezirk bauvorhabenEntity_sb_08 = new Stadtbezirk();
        bauvorhabenEntity_sb_08.setNummer("08");
        bauvorhabenEntity_sb_08.setName("Stadtbezirk 8");

        final Stadtbezirk bauvorhabenEntity_sb_20 = new Stadtbezirk();
        bauvorhabenEntity_sb_20.setNummer("20");
        bauvorhabenEntity_sb_20.setName("Stadtbezirk 20");

        final VerortungMultiPolygon bauvorhabenEntityVerortung = new VerortungMultiPolygon();
        bauvorhabenEntityVerortung.setStadtbezirke(
            Stream.of(bauvorhabenEntity_sb_20, bauvorhabenEntity_sb_08).collect(Collectors.toSet())
        );
        bauvorhabenEntity.setVerortung(bauvorhabenEntityVerortung);
        bauvorhabenEntity.setBauvorhabenNummer("08_0001");

        // Saved Bauvorhaben
        final Bauvorhaben saveResult = new Bauvorhaben();
        saveResult.setId(UUID.randomUUID());

        final Stadtbezirk saveResult_sb_08 = new Stadtbezirk();
        saveResult_sb_08.setNummer("08");
        saveResult_sb_08.setName("Stadtbezirk 8");

        final Stadtbezirk saveResult_sb_20 = new Stadtbezirk();
        saveResult_sb_20.setNummer("20");
        saveResult_sb_20.setName("Stadtbezirk 20");

        final VerortungMultiPolygon saveResultVerortung = new VerortungMultiPolygon();
        saveResultVerortung.setStadtbezirke(Stream.of(saveResult_sb_20, saveResult_sb_08).collect(Collectors.toSet()));
        saveResult.setVerortung(saveResultVerortung);
        saveResult.setBauvorhabenNummer("08_0001");

        Mockito.when(this.globalCounterRepository.findByCounterType(CounterType.NUMMER_BAUVORHABEN)).thenReturn(
            Optional.empty()
        );
        final GlobalCounter bauvorhabennummerEntity = new GlobalCounter();
        bauvorhabennummerEntity.setCounterType(CounterType.NUMMER_BAUVORHABEN);
        bauvorhabennummerEntity.setCounter(1);

        final GlobalCounter saveBauvorhabennummer = new GlobalCounter();
        saveBauvorhabennummer.setId(UUID.randomUUID());
        saveBauvorhabennummer.setCounterType(CounterType.NUMMER_BAUVORHABEN);
        saveBauvorhabennummer.setCounter(1);

        Mockito.when(this.globalCounterRepository.saveAndFlush(bauvorhabennummerEntity)).thenReturn(
            saveBauvorhabennummer
        );

        Mockito.when(this.bauvorhabenRepository.saveAndFlush(bauvorhabenEntity)).thenReturn(saveResult);

        final BauvorhabenModel result = this.bauvorhabenService.saveBauvorhaben(bauvorhaben, null);

        // Expected BauvorhabenModel
        final BauvorhabenModel expected = new BauvorhabenModel();
        expected.setId(saveResult.getId());

        final StadtbezirkModel expected_sb_08 = new StadtbezirkModel();
        expected_sb_08.setNummer("08");
        expected_sb_08.setName("Stadtbezirk 8");

        final StadtbezirkModel expected_sb_20 = new StadtbezirkModel();
        expected_sb_20.setNummer("20");
        expected_sb_20.setName("Stadtbezirk 20");

        final VerortungMultiPolygonModel expectedVerortung = new VerortungMultiPolygonModel();
        expectedVerortung.setStadtbezirke(Stream.of(expected_sb_20, expected_sb_08).collect(Collectors.toSet()));
        expected.setVerortung(expectedVerortung);
        expected.setBauvorhabenNummer("08_0001");

        assertThat(result, is(expected));

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).saveAndFlush(bauvorhabenEntity);
    }

    @Test
    void saveBauvorhabenReferencedByAbfrage()
        throws
            EntityNotFoundException,
            UniqueViolationException,
            OptimisticLockingException,
            EntityIsReferencedException,
            UserRoleNotAllowedException,
            CalculationException,
            ReportingException
    {
        final UUID abfrageId = UUID.randomUUID();
        final BauvorhabenModel bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setId(null);

        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        bauvorhabenEntity.setId(bauvorhaben.getId());

        final Bauvorhaben saveResult = new Bauvorhaben();
        saveResult.setId(UUID.randomUUID());

        Mockito.when(this.bauvorhabenRepository.saveAndFlush(bauvorhabenEntity)).thenReturn(saveResult);

        final BauleitplanverfahrenModel abfrage = new BauleitplanverfahrenModel();
        abfrage.setId(abfrageId);

        final BauleitplanverfahrenModel abfrageToSave = new BauleitplanverfahrenModel();
        abfrageToSave.setId(abfrageId);
        abfrageToSave.setBauvorhaben(saveResult.getId());

        final BauleitplanverfahrenModel savedAbfrage = new BauleitplanverfahrenModel();
        savedAbfrage.setId(abfrageId);
        savedAbfrage.setBauvorhaben(saveResult.getId());

        Mockito.when(this.abfrageService.getById(abfrageId)).thenReturn(abfrage);
        Mockito.when(this.abfrageService.save(abfrageToSave)).thenReturn(savedAbfrage);

        final BauvorhabenModel result = this.bauvorhabenService.saveBauvorhaben(bauvorhaben, abfrageId);

        final BauvorhabenModel expected = new BauvorhabenModel();
        expected.setId(saveResult.getId());

        assertThat(result, is(expected));

        final BauleitplanverfahrenModel expectedAbfrage = new BauleitplanverfahrenModel();
        expectedAbfrage.setId(abfrageId);
        expectedAbfrage.setBauvorhaben(result.getId());
        assertThat(savedAbfrage, is(expectedAbfrage));

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).saveAndFlush(bauvorhabenEntity);
        Mockito.verify(this.abfrageService, Mockito.times(1)).getById(abfrageId);
    }

    @Test
    void throwEntityNotFoundExceptionSaveBauvorhabenReferencedByAbfrage()
        throws EntityNotFoundException, UserRoleNotAllowedException
    {
        final UUID abfrageId = UUID.randomUUID();
        final BauvorhabenModel bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setId(null);

        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        bauvorhabenEntity.setId(bauvorhaben.getId());

        final Bauvorhaben saveResult = new Bauvorhaben();
        saveResult.setId(UUID.randomUUID());

        Mockito.when(this.bauvorhabenRepository.saveAndFlush(bauvorhabenEntity)).thenReturn(saveResult);

        final Bauleitplanverfahren abfrage = new Bauleitplanverfahren();
        abfrage.setId(abfrageId);

        Mockito.when(this.abfrageService.getById(abfrage.getId())).thenThrow(
            new EntityNotFoundException("Abfrage nicht gefunden")
        );

        Assertions.assertThrows(EntityNotFoundException.class, () ->
            this.bauvorhabenService.saveBauvorhaben(bauvorhaben, abfrageId)
        );

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).saveAndFlush(bauvorhabenEntity);
        Mockito.verify(this.abfrageService, Mockito.times(1)).getById(abfrageId);
    }

    @Test
    void throwEntityIsReferencedExceptionSaveBauvorhabenReferencedByAbfrage()
        throws
            EntityNotFoundException,
            UniqueViolationException,
            OptimisticLockingException,
            EntityIsReferencedException,
            UserRoleNotAllowedException
    {
        final UUID abfrageId = UUID.randomUUID();
        final BauvorhabenModel bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setId(null);

        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        bauvorhabenEntity.setId(bauvorhaben.getId());

        final Bauvorhaben saveResult = new Bauvorhaben();
        saveResult.setId(UUID.randomUUID());

        Mockito.when(this.bauvorhabenRepository.saveAndFlush(bauvorhabenEntity)).thenReturn(saveResult);

        final BauleitplanverfahrenModel abfrage = new BauleitplanverfahrenModel();
        abfrage.setId(abfrageId);
        final BauvorhabenModel abfrageBauvorhaben = new BauvorhabenModel();
        abfrageBauvorhaben.setId(UUID.randomUUID());
        abfrageBauvorhaben.setNameVorhaben("Name Bauvorhaben");
        abfrage.setBauvorhaben(abfrageBauvorhaben.getId());

        Mockito.when(this.abfrageService.getById(abfrageId)).thenReturn(abfrage);

        Assertions.assertThrows(EntityIsReferencedException.class, () ->
            this.bauvorhabenService.saveBauvorhaben(bauvorhaben, abfrageId)
        );

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).saveAndFlush(bauvorhabenEntity);
        Mockito.verify(this.abfrageService, Mockito.times(1)).getById(abfrageId);
    }

    @Test
    void updateBauvorhabenTest()
        throws
            EntityNotFoundException,
            UniqueViolationException,
            OptimisticLockingException,
            FileHandlingFailedException,
            EntityIsReferencedException,
            UserRoleNotAllowedException,
            ReportingException
    {
        final BauvorhabenModel bauvorhabenModel = new BauvorhabenModel();
        bauvorhabenModel.setId(UUID.randomUUID());
        bauvorhabenModel.setNameVorhaben("BauvorhabenTest");

        final Bauvorhaben entity = this.bauvorhabenDomainMapper.model2Entity(bauvorhabenModel);

        Mockito.when(this.bauvorhabenRepository.findById(entity.getId())).thenReturn(Optional.of(entity));
        Mockito.when(this.bauvorhabenRepository.existsById(entity.getId())).thenReturn(true);
        Mockito.when(this.bauvorhabenRepository.getReferenceById(entity.getId())).thenReturn(entity);
        Mockito.when(this.bauvorhabenRepository.saveAndFlush(entity)).thenReturn(entity);

        final BauvorhabenModel result = this.bauvorhabenService.updateBauvorhaben(bauvorhabenModel);

        final BauvorhabenModel expected = new BauvorhabenModel();
        expected.setId(bauvorhabenModel.getId());

        assertThat(result, is(bauvorhabenModel));

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).findById(entity.getId());
        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).saveAndFlush(entity);
        Mockito.verify(
            this.dokumentService,
            Mockito.times(1)
        ).deleteDokumenteFromOriginalDokumentenListWhichAreMissingInParameterAdaptedDokumentenListe(
            Mockito.isNull(),
            Mockito.isNull()
        );
    }

    @Test
    void deleteBauvorhaben() throws EntityNotFoundException, EntityIsReferencedException, ReportingException {
        final UUID id = UUID.randomUUID();

        final Bauvorhaben entity = new Bauvorhaben();
        entity.setId(id);

        Mockito.when(this.bauvorhabenRepository.findById(entity.getId())).thenReturn(Optional.of(entity));
        Mockito.when(this.bauvorhabenRepository.existsById(entity.getId())).thenReturn(true);
        Mockito.when(this.bauvorhabenRepository.getReferenceById(entity.getId())).thenReturn(entity);
        Mockito.when(this.abfrageRepository.findNamesByBauvorhabenId(entity.getId())).thenReturn(List.of());

        this.bauvorhabenService.deleteBauvorhaben(id);

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).findById(entity.getId());
        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).deleteById(id);
    }

    @Test
    void deleteBauvorhabenOfAbfrageException() {
        final UUID id = UUID.randomUUID();

        final Bauvorhaben entity = new Bauvorhaben();
        entity.setId(id);

        final Bauleitplanverfahren abfrage = new Bauleitplanverfahren();
        abfrage.setName("test1");

        Mockito.when(this.bauvorhabenRepository.findById(entity.getId())).thenReturn(Optional.of(entity));
        Mockito.when(this.bauvorhabenRepository.existsById(entity.getId())).thenReturn(true);
        Mockito.when(this.bauvorhabenRepository.getReferenceById(entity.getId())).thenReturn(entity);
        Mockito.when(this.abfrageRepository.findNamesByBauvorhabenId(entity.getId())).thenReturn(
            List.of(abfrage.getName())
        );

        assertThrows(EntityIsReferencedException.class, () -> this.bauvorhabenService.deleteBauvorhaben(id));

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).findById(entity.getId());
        Mockito.verify(this.bauvorhabenRepository, Mockito.times(0)).deleteById(id);
    }

    @Test
    void deleteBauvorhabenOfInfrastruktureinrichtungException() {
        final UUID id = UUID.randomUUID();

        final Bauvorhaben entity = new Bauvorhaben();
        entity.setId(id);

        final Kinderkrippe kinderkrippe = new Kinderkrippe();
        kinderkrippe.setNameEinrichtung("Kinderkrippe");

        Mockito.when(this.bauvorhabenRepository.findById(entity.getId())).thenReturn(Optional.of(entity));
        Mockito.when(this.bauvorhabenRepository.existsById(entity.getId())).thenReturn(true);
        Mockito.when(this.bauvorhabenRepository.getReferenceById(entity.getId())).thenReturn(entity);
        Mockito.when(
            this.infrastruktureinrichtungRepository.findNamesEinrichtungByBauvorhabenId(entity.getId())
        ).thenReturn(List.of(kinderkrippe.getNameEinrichtung()));

        assertThrows(EntityIsReferencedException.class, () -> this.bauvorhabenService.deleteBauvorhaben(id));

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).findById(entity.getId());
        Mockito.verify(this.bauvorhabenRepository, Mockito.times(0)).deleteById(id);
    }

    @Test
    void changeRelevanteAbfragevarianteSetNewRelevanteAbfragevarianteTest()
        throws
            AbfrageStatusNotAllowedException,
            EntityNotFoundException,
            BauvorhabenNotReferencedException,
            UniqueViolationException,
            OptimisticLockingException,
            EntityIsReferencedException,
            UserRoleNotAllowedException,
            ReportingException
    {
        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        final Bauvorhaben bauvorhabenSaved = new Bauvorhaben();
        bauvorhabenEntity.setId(UUID.randomUUID());
        bauvorhabenSaved.setId(bauvorhabenEntity.getId());
        final AbfragevarianteBauleitplanverfahren abfragevarianteBauleitplanverfahren =
            new AbfragevarianteBauleitplanverfahren();
        abfragevarianteBauleitplanverfahren.setId(UUID.randomUUID());

        final AbfrageModel abfrageModel = new BauleitplanverfahrenModel();
        abfrageModel.setId(UUID.randomUUID());
        abfrageModel.setName("test1");
        abfrageModel.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);
        abfrageModel.setBauvorhaben(bauvorhabenEntity.getId());

        Mockito.when(
            this.abfrageService.getByAbfragevarianteId(abfragevarianteBauleitplanverfahren.getId())
        ).thenReturn(abfrageModel);
        Mockito.when(bauvorhabenRepository.findById(bauvorhabenEntity.getId())).thenReturn(
            Optional.of(bauvorhabenEntity)
        );
        Mockito.when(bauvorhabenRepository.existsById(bauvorhabenEntity.getId())).thenReturn(true);
        Mockito.when(bauvorhabenRepository.getReferenceById(bauvorhabenEntity.getId())).thenReturn(bauvorhabenEntity);

        Mockito.doCallRealMethod()
            .when(abfrageService)
            .throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
                Mockito.any(AbfrageModel.class),
                Mockito.any(StatusAbfrage.class)
            );

        Mockito.when(abfragevarianteRepository.findById(abfragevarianteBauleitplanverfahren.getId())).thenReturn(
            Optional.of(abfragevarianteBauleitplanverfahren)
        );
        Mockito.when(abfragevarianteRepository.existsById(abfragevarianteBauleitplanverfahren.getId())).thenReturn(
            true
        );
        Mockito.when(
            abfragevarianteRepository.getReferenceById(abfragevarianteBauleitplanverfahren.getId())
        ).thenReturn(abfragevarianteBauleitplanverfahren);

        bauvorhabenSaved.setRelevanteAbfragevariante(abfragevarianteBauleitplanverfahren);
        Mockito.when(this.bauvorhabenRepository.saveAndFlush(bauvorhabenSaved)).thenReturn(bauvorhabenSaved);

        this.bauvorhabenService.changeRelevanteAbfragevariante(abfragevarianteBauleitplanverfahren.getId());

        final Bauvorhaben bauvorhabenToVerify = new Bauvorhaben();
        bauvorhabenToVerify.setId(bauvorhabenEntity.getId());
        bauvorhabenToVerify.setRelevanteAbfragevariante(abfragevarianteBauleitplanverfahren);

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).saveAndFlush(bauvorhabenToVerify);
        Mockito.verify(this.abfrageService, Mockito.times(1)).getByAbfragevarianteId(
            abfragevarianteBauleitplanverfahren.getId()
        );
        Mockito.verify(
            this.abfrageService,
            Mockito.times(1)
        ).throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
            Mockito.any(AbfrageModel.class),
            Mockito.any(StatusAbfrage.class)
        );
    }

    @Test
    void changeRelevanteAbfragevarianteUnsetRelevanteAbfragevarianteTest()
        throws
            AbfrageStatusNotAllowedException,
            EntityNotFoundException,
            BauvorhabenNotReferencedException,
            UniqueViolationException,
            OptimisticLockingException,
            EntityIsReferencedException,
            UserRoleNotAllowedException,
            ReportingException
    {
        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        final Bauvorhaben bauvorhabenSaved = new Bauvorhaben();
        bauvorhabenEntity.setId(UUID.randomUUID());
        bauvorhabenSaved.setId(bauvorhabenEntity.getId());
        final AbfragevarianteBauleitplanverfahren abfragevarianteBauleitplanverfahren =
            new AbfragevarianteBauleitplanverfahren();
        abfragevarianteBauleitplanverfahren.setId(UUID.randomUUID());
        bauvorhabenEntity.setRelevanteAbfragevariante(abfragevarianteBauleitplanverfahren);

        final AbfrageModel abfrageModel = new BauleitplanverfahrenModel();
        abfrageModel.setId(UUID.randomUUID());
        abfrageModel.setName("test1");
        abfrageModel.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);
        abfrageModel.setBauvorhaben(bauvorhabenEntity.getId());

        Mockito.when(
            this.abfrageService.getByAbfragevarianteId(abfragevarianteBauleitplanverfahren.getId())
        ).thenReturn(abfrageModel);
        Mockito.when(bauvorhabenRepository.findById(bauvorhabenEntity.getId())).thenReturn(
            Optional.of(bauvorhabenEntity)
        );
        Mockito.when(bauvorhabenRepository.existsById(bauvorhabenEntity.getId())).thenReturn(true);
        Mockito.when(bauvorhabenRepository.getReferenceById(bauvorhabenEntity.getId())).thenReturn(bauvorhabenEntity);

        Mockito.doCallRealMethod()
            .when(abfrageService)
            .throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
                Mockito.any(AbfrageModel.class),
                Mockito.any(StatusAbfrage.class)
            );

        Mockito.when(abfragevarianteRepository.findById(abfragevarianteBauleitplanverfahren.getId())).thenReturn(
            Optional.of(abfragevarianteBauleitplanverfahren)
        );
        Mockito.when(abfragevarianteRepository.existsById(abfragevarianteBauleitplanverfahren.getId())).thenReturn(
            true
        );
        Mockito.when(
            abfragevarianteRepository.getReferenceById(abfragevarianteBauleitplanverfahren.getId())
        ).thenReturn(abfragevarianteBauleitplanverfahren);

        Mockito.when(this.bauvorhabenRepository.saveAndFlush(bauvorhabenSaved)).thenReturn(bauvorhabenSaved);

        this.bauvorhabenService.changeRelevanteAbfragevariante(abfragevarianteBauleitplanverfahren.getId());

        final Bauvorhaben bauvorhabenToVerify = new Bauvorhaben();
        bauvorhabenToVerify.setId(bauvorhabenEntity.getId());
        bauvorhabenToVerify.setRelevanteAbfragevariante(null);

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(1)).saveAndFlush(bauvorhabenToVerify);
        Mockito.verify(this.abfrageService, Mockito.times(1)).getByAbfragevarianteId(
            abfragevarianteBauleitplanverfahren.getId()
        );
    }

    @Test
    void changeRelevanteAbfragevarianteUniqueViolationExceptionTest()
        throws AbfrageStatusNotAllowedException, EntityNotFoundException, UserRoleNotAllowedException
    {
        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        bauvorhabenEntity.setId(UUID.randomUUID());
        final AbfragevarianteBauleitplanverfahren abfragevarianteBauleitplanverfahren =
            new AbfragevarianteBauleitplanverfahren();
        abfragevarianteBauleitplanverfahren.setId(UUID.randomUUID());

        bauvorhabenEntity.setRelevanteAbfragevariante(abfragevarianteBauleitplanverfahren);

        final AbfrageModel abfrageModel = new BauleitplanverfahrenModel();
        abfrageModel.setId(UUID.randomUUID());
        abfrageModel.setName("test1");
        abfrageModel.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);
        abfrageModel.setBauvorhaben(bauvorhabenEntity.getId());

        final UUID otherAbfragevariante = UUID.randomUUID();
        Mockito.when(this.abfrageService.getByAbfragevarianteId(otherAbfragevariante)).thenReturn(abfrageModel);
        Mockito.when(
            this.abfrageService.getByAbfragevarianteId(abfragevarianteBauleitplanverfahren.getId())
        ).thenReturn(abfrageModel);
        Mockito.when(bauvorhabenRepository.findById(bauvorhabenEntity.getId())).thenReturn(
            Optional.of(bauvorhabenEntity)
        );
        Mockito.when(bauvorhabenRepository.existsById(bauvorhabenEntity.getId())).thenReturn(true);
        Mockito.when(bauvorhabenRepository.getReferenceById(bauvorhabenEntity.getId())).thenReturn(bauvorhabenEntity);

        Mockito.doCallRealMethod()
            .when(abfrageService)
            .throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
                Mockito.any(AbfrageModel.class),
                Mockito.any(StatusAbfrage.class)
            );

        Mockito.when(abfragevarianteRepository.findById(abfragevarianteBauleitplanverfahren.getId())).thenReturn(
            Optional.of(abfragevarianteBauleitplanverfahren)
        );
        Mockito.when(abfragevarianteRepository.existsById(abfragevarianteBauleitplanverfahren.getId())).thenReturn(
            true
        );
        Mockito.when(
            abfragevarianteRepository.getReferenceById(abfragevarianteBauleitplanverfahren.getId())
        ).thenReturn(abfragevarianteBauleitplanverfahren);

        assertThrows(UniqueViolationException.class, () ->
            this.bauvorhabenService.changeRelevanteAbfragevariante(otherAbfragevariante)
        );

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(0)).saveAndFlush(Mockito.any());
        Mockito.verify(this.abfrageService, Mockito.times(1)).getByAbfragevarianteId(otherAbfragevariante);
        Mockito.verify(this.abfrageService, Mockito.times(1)).getByAbfragevarianteId(
            abfragevarianteBauleitplanverfahren.getId()
        );
        Mockito.verify(
            this.abfrageService,
            Mockito.times(1)
        ).throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
            Mockito.any(AbfrageModel.class),
            Mockito.any(StatusAbfrage.class)
        );
    }

    @Test
    void changeRelevanteAbfragevarianteEntityNotFoundExceptionTest()
        throws AbfrageStatusNotAllowedException, EntityNotFoundException, UserRoleNotAllowedException
    {
        final Bauvorhaben bauvorhabenEntity = new Bauvorhaben();
        bauvorhabenEntity.setId(UUID.randomUUID());
        final AbfragevarianteBauleitplanverfahren abfragevarianteBauleitplanverfahren =
            new AbfragevarianteBauleitplanverfahren();
        abfragevarianteBauleitplanverfahren.setId(UUID.randomUUID());

        final AbfrageModel abfrageModel = new BauleitplanverfahrenModel();
        abfrageModel.setId(UUID.randomUUID());
        abfrageModel.setName("test1");
        abfrageModel.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);
        abfrageModel.setBauvorhaben(bauvorhabenEntity.getId());

        Mockito.when(
            this.abfrageService.getByAbfragevarianteId(abfragevarianteBauleitplanverfahren.getId())
        ).thenReturn(abfrageModel);
        Mockito.when(bauvorhabenRepository.findById(bauvorhabenEntity.getId())).thenReturn(
            Optional.of(bauvorhabenEntity)
        );
        Mockito.when(bauvorhabenRepository.existsById(bauvorhabenEntity.getId())).thenReturn(true);
        Mockito.when(bauvorhabenRepository.getReferenceById(bauvorhabenEntity.getId())).thenReturn(bauvorhabenEntity);

        Mockito.doCallRealMethod()
            .when(abfrageService)
            .throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
                Mockito.any(AbfrageModel.class),
                Mockito.any(StatusAbfrage.class)
            );

        Mockito.when(abfragevarianteRepository.findById(abfragevarianteBauleitplanverfahren.getId())).thenReturn(
            Optional.empty()
        );

        assertThrows(EntityNotFoundException.class, () ->
            this.bauvorhabenService.changeRelevanteAbfragevariante(abfragevarianteBauleitplanverfahren.getId())
        );

        Mockito.verify(this.bauvorhabenRepository, Mockito.times(0)).saveAndFlush(Mockito.any());
        Mockito.verify(this.abfrageService, Mockito.times(1)).getByAbfragevarianteId(
            abfragevarianteBauleitplanverfahren.getId()
        );
        Mockito.verify(
            this.abfrageService,
            Mockito.times(1)
        ).throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
            Mockito.any(AbfrageModel.class),
            Mockito.any(StatusAbfrage.class)
        );
    }

    @Test
    void changeRelevanteAbfragevarianteBauvorhabenNotReferencedExceptionTest()
        throws EntityNotFoundException, AbfrageStatusNotAllowedException, UserRoleNotAllowedException
    {
        UUID abfragevarianteId = UUID.randomUUID();

        final AbfrageModel abfrageModel = new BauleitplanverfahrenModel();
        abfrageModel.setId(UUID.randomUUID());
        abfrageModel.setName("test1");
        abfrageModel.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);

        Mockito.when(this.abfrageService.getByAbfragevarianteId(abfragevarianteId)).thenReturn(abfrageModel);
        Mockito.doCallRealMethod()
            .when(abfrageService)
            .throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
                Mockito.any(AbfrageModel.class),
                Mockito.any(StatusAbfrage.class)
            );

        assertThrows(BauvorhabenNotReferencedException.class, () ->
            this.bauvorhabenService.changeRelevanteAbfragevariante(abfragevarianteId)
        );

        Mockito.verify(this.abfrageService, Mockito.times(1)).getByAbfragevarianteId(abfragevarianteId);
    }

    @Test
    void changeRelevanteAbfragevarianteAbfrageStatusNotAllowedExceptionTest()
        throws EntityNotFoundException, AbfrageStatusNotAllowedException, UserRoleNotAllowedException
    {
        UUID abfragevarianteId = UUID.randomUUID();

        UUID bauvorhabenId = UUID.randomUUID();
        final AbfrageModel abfrageModel = new BauleitplanverfahrenModel();

        abfrageModel.setId(UUID.randomUUID());
        abfrageModel.setName("test1");
        abfrageModel.setStatusAbfrage(StatusAbfrage.ANGELEGT);
        abfrageModel.setBauvorhaben(bauvorhabenId);

        var abfragevariante = new AbfragevarianteBauleitplanverfahren();
        abfragevariante.setId(UUID.randomUUID());

        var bauvorhaben = new Bauvorhaben();
        bauvorhaben.setId(bauvorhabenId);
        bauvorhaben.setRelevanteAbfragevariante(abfragevariante);

        Mockito.when(this.abfrageService.getByAbfragevarianteId(abfragevarianteId)).thenReturn(abfrageModel);
        Mockito.when(this.bauvorhabenRepository.findById(bauvorhabenId)).thenReturn(Optional.of(bauvorhaben));
        Mockito.when(this.bauvorhabenRepository.existsById(bauvorhabenId)).thenReturn(true);
        Mockito.when(this.bauvorhabenRepository.getReferenceById(bauvorhabenId)).thenReturn(bauvorhaben);

        Mockito.doCallRealMethod()
            .when(abfrageService)
            .throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
                Mockito.any(AbfrageModel.class),
                Mockito.any(StatusAbfrage.class)
            );

        assertThrows(AbfrageStatusNotAllowedException.class, () ->
            this.bauvorhabenService.changeRelevanteAbfragevariante(abfragevarianteId)
        );

        Mockito.verify(this.abfrageService, Mockito.times(1)).getByAbfragevarianteId(abfragevarianteId);
        Mockito.verify(
            this.abfrageService,
            Mockito.times(1)
        ).throwAbfrageStatusNotAllowedExceptionWhenStatusAbfrageIsInvalid(
            Mockito.any(AbfrageModel.class),
            Mockito.any(StatusAbfrage.class)
        );
    }

    @Test
    void throwEntityIsReferencedExceptionWhenAbfrageIsReferencingBauvorhaben() throws EntityIsReferencedException {
        final Bauleitplanverfahren abfrage = new Bauleitplanverfahren();
        abfrage.setName("test1");

        final BauvorhabenModel bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setId(UUID.randomUUID());

        Mockito.when(this.abfrageRepository.findNamesByBauvorhabenId(bauvorhaben.getId())).thenReturn(List.of());
        this.bauvorhabenService.throwEntityIsReferencedExceptionWhenAbfrageIsReferencingBauvorhaben(bauvorhaben);
        Mockito.reset(this.abfrageRepository);

        Mockito.when(this.abfrageRepository.findNamesByBauvorhabenId(bauvorhaben.getId())).thenReturn(
            List.of(abfrage.getName())
        );
        assertThrows(EntityIsReferencedException.class, () ->
            this.bauvorhabenService.throwEntityIsReferencedExceptionWhenAbfrageIsReferencingBauvorhaben(bauvorhaben)
        );
        Mockito.reset(this.abfrageRepository);
    }

    @Test
    void throwEntityIsReferencedExceptionWhenInfrastruktureinrichtungIsReferencingBauvorhaben() {
        final Kinderkrippe kinderkrippe = new Kinderkrippe();
        kinderkrippe.setNameEinrichtung("Kinderkrippe");

        final BauvorhabenModel bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setId(UUID.randomUUID());

        Mockito.when(
            this.infrastruktureinrichtungRepository.findNamesEinrichtungByBauvorhabenId(bauvorhaben.getId())
        ).thenReturn(List.of(kinderkrippe.getNameEinrichtung()));
        assertThrows(EntityIsReferencedException.class, () ->
            this.bauvorhabenService.throwEntityIsReferencedExceptionWhenInfrastruktureinrichtungIsReferencingBauvorhaben(
                bauvorhaben
            )
        );
    }
}
