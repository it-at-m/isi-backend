package de.muenchen.isi.domain.service;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

import de.muenchen.isi.IsiBackendApplication;
import de.muenchen.isi.TestConstants;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.HortDto;
import de.muenchen.isi.domain.exception.EntityIsReferencedException;
import de.muenchen.isi.domain.exception.EntityNotFoundException;
import de.muenchen.isi.domain.exception.OptimisticLockingException;
import de.muenchen.isi.domain.exception.ReportingException;
import de.muenchen.isi.domain.model.common.BearbeitungshistorieModel;
import de.muenchen.isi.domain.model.common.PlatzverteilungEintragModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.HausFuerKinderModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.HortModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.InfrastruktureinrichtungModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.KindergartenModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.KinderkrippeModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.MittelschuleModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.NachbarschaftstreffModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.SchuleModel;
import de.muenchen.isi.domain.service.etlInterface.EtlInterfaceService;
import de.muenchen.isi.infrastructure.entity.Bauvorhaben;
import de.muenchen.isi.infrastructure.entity.enums.BearbeitungsArt;
import de.muenchen.isi.infrastructure.entity.enums.lookup.AnlassPlanung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Einrichtungstraeger;
import de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Kooperation;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusInfrastruktureinrichtung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Verfahrensstand;
import de.muenchen.isi.infrastructure.entity.enums.lookup.WesentlicheRechtsgrundlage;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Grundschule;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Hort;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Kindergarten;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Kinderkrippe;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Nachbarschaftstreff;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Schule;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Tagesheim;
import de.muenchen.isi.infrastructure.repository.BauvorhabenRepository;
import de.muenchen.isi.infrastructure.repository.InfrastruktureinrichtungRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
@SpringBootTest(classes = { IsiBackendApplication.class }, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(profiles = { TestConstants.SPRING_UNIT_TEST_PROFILE, TestConstants.SPRING_NO_SECURITY_PROFILE })
@MockitoSettings(strictness = Strictness.LENIENT)
class InfrastruktureinrichtungServiceTest {

    @Autowired
    BauvorhabenRepository bauvorhabenRepository;

    @Autowired
    private InfrastruktureinrichtungService infrastruktureinrichtungService;

    @Autowired
    private InfrastruktureinrichtungRepository infrastruktureinrichtungRepository;

    @MockitoBean
    private EtlInterfaceService etlInterfaceService;

    @PersistenceContext
    private EntityManager entityManager;

    @BeforeEach
    public void beforeEach() {
        infrastruktureinrichtungRepository.deleteAll();
        bauvorhabenRepository.deleteAll();

        Kinderkrippe kinderkrippe1 = new Kinderkrippe();
        kinderkrippe1.setNameEinrichtung("Kinderkrippe 1");
        kinderkrippe1.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        kinderkrippe1.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        kinderkrippe1.setGesamtplaetzeNachBE(10);
        kinderkrippe1.setKinderkrippenplaetzeNachBE(8);
        kinderkrippe1.setEinrichtungstraeger(Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG);
        kinderkrippe1.setSobonRelevant(UncertainBoolean.TRUE);
        kinderkrippe1.setMuenchnerKitafoerderung(true);

        Kinderkrippe kinderkrippe2 = new Kinderkrippe();
        kinderkrippe2.setNameEinrichtung("Kinderkrippe 2");
        kinderkrippe2.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        kinderkrippe2.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        kinderkrippe2.setIntegrationsplaetzeKinderkrippeKePlus(10);
        kinderkrippe2.setIntegrationsplaetzeKinderkrippe(20);
        kinderkrippe2.setBelegungIntegrationsplaetzeKinderkrippe(15);
        kinderkrippe2.setUeberregionaleKinderkrippenplaetze(5);
        kinderkrippe2.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);
        kinderkrippe2.setSobonRelevant(UncertainBoolean.FALSE);
        kinderkrippe2.setMuenchnerKitafoerderung(false);

        Kindergarten kindergarten = new Kindergarten();
        kindergarten.setNameEinrichtung("Kindergarten");
        kindergarten.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        kindergarten.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        kindergarten.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);
        kindergarten.setSobonRelevant(UncertainBoolean.TRUE);
        kindergarten.setMuenchnerKitafoerderung(false);
        kindergarten.setUeberregionaleKindergartenplaetze(9);
        kindergarten.setBelegungIntegrationsplaetzeKindergarten(5);
        kindergarten.setIntegrationsplaetzeKindergartenKePlus(3);
        kindergarten.setSollBelegungKindergartenplaetze(5);
        kindergarten.setSollBelegungKindergartenplaetzeKePlus(5);

        Hort hort = new Hort();
        hort.setSobonRelevant(UncertainBoolean.TRUE);
        hort.setNameEinrichtung("Hort");
        hort.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        hort.setFertigstellungsjahr(2030);
        hort.setFertigstellungsmonat(2);
        hort.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);
        hort.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);

        Tagesheim tagesheim = new Tagesheim();
        tagesheim.setNameEinrichtung("Tagesheim");
        tagesheim.setStatus(StatusInfrastruktureinrichtung.PLANUNG_ZURUECKGEZOGEN);
        tagesheim.setFertigstellungsjahr(2030);
        tagesheim.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);
        tagesheim.setEinrichtungstraeger(Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG);

        Grundschule grundschule = new Grundschule();
        grundschule.setNameEinrichtung("Grundschule");
        grundschule.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        grundschule.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        grundschule.setSchule(new Schule());
        grundschule.getSchule().setAnzahlKlassen(5);
        grundschule.getSchule().setAnzahlPlaetze(50);

        Nachbarschaftstreff nachbarschaftstreff = new Nachbarschaftstreff();
        nachbarschaftstreff.setNameEinrichtung("Nachbarschaftstreff");
        nachbarschaftstreff.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        nachbarschaftstreff.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        nachbarschaftstreff.setSobonRelevant(UncertainBoolean.FALSE);
        nachbarschaftstreff.setKooperation(Kooperation.SONSTIGES);
        nachbarschaftstreff.setKooperationFreieEingabe("freie Eingabe");

        infrastruktureinrichtungRepository.saveAll(
            List.of(kinderkrippe1, kinderkrippe2, kindergarten, hort, tagesheim, grundschule, nachbarschaftstreff)
        );
    }

    @Test
    @Transactional
    void getInfrastruktureinrichtungById() throws EntityNotFoundException {
        var entity = infrastruktureinrichtungRepository.findAll().get(0);

        var bauvorhaben = new Bauvorhaben();
        bauvorhaben.setNameVorhaben("Bauvorhaben");
        bauvorhaben.setVerfahrensstand(Verfahrensstand.RAHMENPLANUNG);
        bauvorhaben.setWesentlicheRechtsgrundlage(List.of(WesentlicheRechtsgrundlage.EINFACHER_BEBAUUNGSPLAN));
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        bauvorhaben = bauvorhabenRepository.saveAndFlush(bauvorhaben);
        entity.setBauvorhaben(bauvorhaben);
        entity = infrastruktureinrichtungRepository.saveAndFlush(entity);

        final var model = infrastruktureinrichtungService.getInfrastruktureinrichtungById(entity.getId());

        assertThat(model.getNameEinrichtung(), is(entity.getNameEinrichtung()));
        assertThat(model.getBauvorhaben(), is(bauvorhaben.getId()));
        assertThat(model.getInfrastruktureinrichtungTyp(), is(entity.getInfrastruktureinrichtungTyp()));
        assertThat(model.getId(), is(entity.getId()));

        Assertions.assertThrows(EntityNotFoundException.class, () ->
            this.infrastruktureinrichtungService.getInfrastruktureinrichtungById(UUID.randomUUID())
        );
    }

    @Test
    @Transactional
    void saveInfrastruktureinrichtung() throws OptimisticLockingException, EntityNotFoundException, ReportingException {
        var bauvorhaben = new Bauvorhaben();
        bauvorhaben.setNameVorhaben("Bauvorhaben");
        bauvorhaben.setVerfahrensstand(Verfahrensstand.RAHMENPLANUNG);
        bauvorhaben.setWesentlicheRechtsgrundlage(List.of(WesentlicheRechtsgrundlage.EINFACHER_BEBAUUNGSPLAN));
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        bauvorhaben = bauvorhabenRepository.saveAndFlush(bauvorhaben);

        MittelschuleModel mittelschule = new MittelschuleModel();
        mittelschule.setNameEinrichtung("Mittelschule");
        mittelschule.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        mittelschule.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        mittelschule.setSchule(new SchuleModel());
        mittelschule.getSchule().setAnzahlKlassen(3);
        mittelschule.getSchule().setAnzahlPlaetze(30);
        mittelschule.setBauvorhaben(bauvorhaben.getId());

        final var savedMittelschule = this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(mittelschule);

        assertThat(savedMittelschule.getId(), is(notNullValue()));
        assertThat(savedMittelschule.getVersion(), is(0L));
        assertThat(savedMittelschule.getBearbeitungshistorie().size(), is(1));
        assertThat(savedMittelschule.getBearbeitungshistorie().get(0).getArt(), is(BearbeitungsArt.ERSTELLT));
        assertThat(savedMittelschule.getNameEinrichtung(), is(mittelschule.getNameEinrichtung()));
        assertThat(savedMittelschule.getBauvorhaben(), is(bauvorhaben.getId()));
        assertThat(savedMittelschule.getInfrastruktureinrichtungTyp(), is(InfrastruktureinrichtungTyp.MITTELSCHULE));
        assertThat(savedMittelschule.getClass(), is(mittelschule.getClass()));
        assertThat(
            ((MittelschuleModel) savedMittelschule).getSchule().getAnzahlKlassen(),
            is(mittelschule.getSchule().getAnzahlKlassen())
        );
        assertThat(
            ((MittelschuleModel) savedMittelschule).getSchule().getAnzahlPlaetze(),
            is(mittelschule.getSchule().getAnzahlPlaetze())
        );

        Mockito.verify(this.etlInterfaceService, Mockito.times(1)).etlInterfaceTriggerInfrastruktureinrichtungJob(
            savedMittelschule.getId()
        );
    }

    @Test
    @Transactional
    void saveInfrastruktureinrichtungNachbarschaftstreff()
        throws OptimisticLockingException, EntityNotFoundException, ReportingException
    {
        var bauvorhaben = new Bauvorhaben();
        bauvorhaben.setNameVorhaben("Bauvorhaben");
        bauvorhaben.setVerfahrensstand(Verfahrensstand.RAHMENPLANUNG);
        bauvorhaben.setWesentlicheRechtsgrundlage(List.of(WesentlicheRechtsgrundlage.EINFACHER_BEBAUUNGSPLAN));
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        bauvorhaben = bauvorhabenRepository.saveAndFlush(bauvorhaben);

        NachbarschaftstreffModel nachbarschaftstreff = new NachbarschaftstreffModel();
        nachbarschaftstreff.setNameEinrichtung("Nachbarschaftstreff Riem Arcaden");
        nachbarschaftstreff.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        nachbarschaftstreff.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        nachbarschaftstreff.setKooperation(Kooperation.SONSTIGES);
        nachbarschaftstreff.setKooperationFreieEingabe("meine persönliche Kooperation");
        nachbarschaftstreff.setSobonRelevant(UncertainBoolean.TRUE);
        nachbarschaftstreff.setBauvorhaben(bauvorhaben.getId());

        final var savedNachbarschaftstreff = this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(
            nachbarschaftstreff
        );

        assertThat(savedNachbarschaftstreff.getId(), is(notNullValue()));
        assertThat(savedNachbarschaftstreff.getVersion(), is(0L));
        assertThat(savedNachbarschaftstreff.getNameEinrichtung(), is("Nachbarschaftstreff Riem Arcaden"));
        assertThat(savedNachbarschaftstreff.getBauvorhaben(), is(bauvorhaben.getId()));
        assertThat(
            savedNachbarschaftstreff.getInfrastruktureinrichtungTyp(),
            is(InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF)
        );
        assertThat(savedNachbarschaftstreff.getClass(), is(nachbarschaftstreff.getClass()));
        assertThat(((NachbarschaftstreffModel) savedNachbarschaftstreff).getKooperation(), is(Kooperation.SONSTIGES));
        assertThat(
            ((NachbarschaftstreffModel) savedNachbarschaftstreff).getKooperationFreieEingabe(),
            is("meine persönliche Kooperation")
        );
        assertThat(((NachbarschaftstreffModel) savedNachbarschaftstreff).getSobonRelevant(), is(UncertainBoolean.TRUE));

        Mockito.verify(this.etlInterfaceService, Mockito.times(1)).etlInterfaceTriggerInfrastruktureinrichtungJob(
            savedNachbarschaftstreff.getId()
        );
    }

    @Test
    @Transactional
    void updateInfrastruktureinrichtung()
        throws OptimisticLockingException, EntityNotFoundException, ReportingException
    {
        var bauvorhaben = new Bauvorhaben();
        bauvorhaben.setNameVorhaben("Bauvorhaben");
        bauvorhaben.setVerfahrensstand(Verfahrensstand.RAHMENPLANUNG);
        bauvorhaben.setWesentlicheRechtsgrundlage(List.of(WesentlicheRechtsgrundlage.EINFACHER_BEBAUUNGSPLAN));
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        bauvorhaben = bauvorhabenRepository.saveAndFlush(bauvorhaben);

        MittelschuleModel mittelschule = new MittelschuleModel();
        mittelschule.setNameEinrichtung("Mittelschule");
        mittelschule.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        mittelschule.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        mittelschule.setSchule(new SchuleModel());
        mittelschule.getSchule().setAnzahlKlassen(3);
        mittelschule.getSchule().setAnzahlPlaetze(30);
        mittelschule.setBauvorhaben(bauvorhaben.getId());

        final var savedMittelschule = this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(mittelschule);
        assertThat(savedMittelschule.getVersion(), is(0L));

        Mockito.verify(this.etlInterfaceService, Mockito.times(1)).etlInterfaceTriggerInfrastruktureinrichtungJob(
            savedMittelschule.getId()
        );
        Mockito.reset(this.etlInterfaceService);

        savedMittelschule.setNameEinrichtung("Mittelschule XXX");
        // Die Historie wird nicht vom Client übernommen, sondern aus der Datenbank fortgeschrieben.
        savedMittelschule.setBearbeitungshistorie(new ArrayList<>());

        final var updatedMittelschule = this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(
            savedMittelschule
        );

        assertThat(updatedMittelschule.getId(), is(savedMittelschule.getId()));
        assertThat(updatedMittelschule.getVersion(), is(1L));
        assertThat(updatedMittelschule.getNameEinrichtung(), is("Mittelschule XXX"));
        assertThat(
            updatedMittelschule.getBearbeitungshistorie().stream().map(BearbeitungshistorieModel::getArt).toList(),
            is(List.of(BearbeitungsArt.ERSTELLT, BearbeitungsArt.AKTUALISIERT))
        );
        assertThat(updatedMittelschule.getBauvorhaben(), is(bauvorhaben.getId()));
        assertThat(updatedMittelschule.getInfrastruktureinrichtungTyp(), is(InfrastruktureinrichtungTyp.MITTELSCHULE));
        assertThat(updatedMittelschule.getClass(), is(savedMittelschule.getClass()));
        assertThat(
            ((MittelschuleModel) updatedMittelschule).getSchule().getAnzahlKlassen(),
            is(((MittelschuleModel) savedMittelschule).getSchule().getAnzahlKlassen())
        );
        assertThat(
            ((MittelschuleModel) updatedMittelschule).getSchule().getAnzahlPlaetze(),
            is(((MittelschuleModel) savedMittelschule).getSchule().getAnzahlPlaetze())
        );

        updatedMittelschule.setVersion(0L);
        Assertions.assertThrows(OptimisticLockingException.class, () ->
            this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(updatedMittelschule)
        );

        updatedMittelschule.setId(UUID.randomUUID());
        Assertions.assertThrows(EntityNotFoundException.class, () ->
            this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(updatedMittelschule)
        );

        Mockito.verify(this.etlInterfaceService, Mockito.times(1)).etlInterfaceTriggerInfrastruktureinrichtungJob(
            savedMittelschule.getId()
        );
        Mockito.reset(this.etlInterfaceService);
    }

    @Test
    @Transactional
    void updateInfrastruktureinrichtungFasstWiederholteAktualisierungenZusammen()
        throws OptimisticLockingException, EntityNotFoundException, ReportingException
    {
        final MittelschuleModel mittelschule = new MittelschuleModel();
        mittelschule.setNameEinrichtung("Mittelschule");
        mittelschule.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        mittelschule.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        mittelschule.setSchule(new SchuleModel());
        mittelschule.getSchule().setAnzahlKlassen(3);
        mittelschule.getSchule().setAnzahlPlaetze(30);

        final var erstellt = this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(mittelschule);
        final var einmalAktualisiert = this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(erstellt);
        final var zweimalAktualisiert = this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(
            einmalAktualisiert
        );

        assertThat(
            zweimalAktualisiert.getBearbeitungshistorie().stream().map(BearbeitungshistorieModel::getArt).toList(),
            is(List.of(BearbeitungsArt.ERSTELLT, BearbeitungsArt.AKTUALISIERT))
        );
    }

    @Test
    @Transactional
    void updateInfrastruktureinrichtungNachbarschaftstreff()
        throws OptimisticLockingException, EntityNotFoundException, ReportingException
    {
        var bauvorhaben = new Bauvorhaben();
        bauvorhaben.setNameVorhaben("Bauvorhaben");
        bauvorhaben.setVerfahrensstand(Verfahrensstand.RAHMENPLANUNG);
        bauvorhaben.setWesentlicheRechtsgrundlage(List.of(WesentlicheRechtsgrundlage.EINFACHER_BEBAUUNGSPLAN));
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        bauvorhaben = bauvorhabenRepository.saveAndFlush(bauvorhaben);

        NachbarschaftstreffModel nachbarschaftstreff = new NachbarschaftstreffModel();
        nachbarschaftstreff.setNameEinrichtung("Nachbarschaftstreff Riem Arcaden");
        nachbarschaftstreff.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        nachbarschaftstreff.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        nachbarschaftstreff.setKooperation(Kooperation.SONSTIGES);
        nachbarschaftstreff.setKooperationFreieEingabe("meine persönliche Kooperation");
        nachbarschaftstreff.setSobonRelevant(UncertainBoolean.TRUE);
        nachbarschaftstreff.setBauvorhaben(bauvorhaben.getId());

        final var savedNachbarschaftstreff = this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(
            nachbarschaftstreff
        );
        assertThat(savedNachbarschaftstreff.getVersion(), is(0L));

        Mockito.verify(this.etlInterfaceService, Mockito.times(1)).etlInterfaceTriggerInfrastruktureinrichtungJob(
            savedNachbarschaftstreff.getId()
        );
        Mockito.reset(this.etlInterfaceService);

        savedNachbarschaftstreff.setNameEinrichtung("Nachbarschaftstreff Platz der Menschenrechte");

        final var updatedNachbarschaftstreff = this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(
            savedNachbarschaftstreff
        );

        assertThat(updatedNachbarschaftstreff.getId(), is(savedNachbarschaftstreff.getId()));
        assertThat(updatedNachbarschaftstreff.getVersion(), is(1L));
        assertThat(updatedNachbarschaftstreff.getNameEinrichtung(), is("Nachbarschaftstreff Platz der Menschenrechte"));
        assertThat(updatedNachbarschaftstreff.getBauvorhaben(), is(bauvorhaben.getId()));
        assertThat(
            updatedNachbarschaftstreff.getInfrastruktureinrichtungTyp(),
            is(InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF)
        );
        assertThat(updatedNachbarschaftstreff.getClass(), is(savedNachbarschaftstreff.getClass()));
        assertThat(((NachbarschaftstreffModel) updatedNachbarschaftstreff).getKooperation(), is(Kooperation.SONSTIGES));
        assertThat(
            ((NachbarschaftstreffModel) updatedNachbarschaftstreff).getKooperationFreieEingabe(),
            is("meine persönliche Kooperation")
        );
        assertThat(
            ((NachbarschaftstreffModel) updatedNachbarschaftstreff).getSobonRelevant(),
            is(UncertainBoolean.TRUE)
        );

        updatedNachbarschaftstreff.setVersion(0L);
        Assertions.assertThrows(OptimisticLockingException.class, () ->
            this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(updatedNachbarschaftstreff)
        );

        updatedNachbarschaftstreff.setId(UUID.randomUUID());
        Assertions.assertThrows(EntityNotFoundException.class, () ->
            this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(updatedNachbarschaftstreff)
        );

        Mockito.verify(this.etlInterfaceService, Mockito.times(1)).etlInterfaceTriggerInfrastruktureinrichtungJob(
            savedNachbarschaftstreff.getId()
        );
        Mockito.reset(this.etlInterfaceService);
    }

    @Test
    @Transactional
    void deleteInfrastruktureinrichtungById() throws EntityIsReferencedException, EntityNotFoundException {
        final var entity = infrastruktureinrichtungRepository.findAll().get(0);

        this.infrastruktureinrichtungService.deleteInfrastruktureinrichtungById(entity.getId());

        Assertions.assertThrows(EntityNotFoundException.class, () ->
            this.infrastruktureinrichtungService.deleteInfrastruktureinrichtungById(entity.getId())
        );
    }

    @Test
    @Transactional
    void throwEntityIsReferencedExceptionWhenInfrastruktureinrichtungIsReferencingBauvorhaben() throws EntityIsReferencedException {
        this.infrastruktureinrichtungService.throwEntityIsReferencedExceptionWhenInfrastruktureinrichtungIsReferencingBauvorhaben(
            new KinderkrippeModel()
        );

        var bauvorhaben = new Bauvorhaben();
        bauvorhaben.setNameVorhaben("Bauvorhaben");
        bauvorhaben.setVerfahrensstand(Verfahrensstand.RAHMENPLANUNG);
        bauvorhaben.setWesentlicheRechtsgrundlage(List.of(WesentlicheRechtsgrundlage.EINFACHER_BEBAUUNGSPLAN));
        bauvorhaben.setSobonRelevant(UncertainBoolean.FALSE);
        bauvorhaben = bauvorhabenRepository.saveAndFlush(bauvorhaben);

        final InfrastruktureinrichtungModel infrastruktureinrichtung = new KindergartenModel();
        infrastruktureinrichtung.setBauvorhaben(bauvorhaben.getId());
        Assertions.assertThrows(EntityIsReferencedException.class, () ->
            this.infrastruktureinrichtungService.throwEntityIsReferencedExceptionWhenInfrastruktureinrichtungIsReferencingBauvorhaben(
                infrastruktureinrichtung
            )
        );
    }

    /**
     * ISI2-876: Die Platzverteilungen eines Hauses für Kinder werden als jsonb gespeichert und unverändert wieder gelesen.
     * Der EntityManager wird vor dem Lesen geleert, damit die Werte wirklich aus der Datenbank kommen.
     */
    @Test
    @Transactional
    void saveInfrastruktureinrichtungMitPlatzverteilung()
        throws OptimisticLockingException, EntityNotFoundException, ReportingException
    {
        final var hausFuerKinder = new HausFuerKinderModel();
        hausFuerKinder.setNameEinrichtung("Haus für Kinder");
        hausFuerKinder.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        hausFuerKinder.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        hausFuerKinder.setSobonRelevant(UncertainBoolean.FALSE);
        hausFuerKinder.setVerteilungKitaplanungsbereiche(List.of(eintrag("21_45", 60), eintrag("22_15", 40)));
        hausFuerKinder.setVerteilungGrundschulsprengel(List.of(eintrag("101", 50), eintrag("102", 50)));

        final var saved = this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(hausFuerKinder);
        entityManager.flush();
        entityManager.clear();
        final var loaded = (HausFuerKinderModel) this.infrastruktureinrichtungService.getInfrastruktureinrichtungById(
            saved.getId()
        );

        assertThat(loaded.getVerteilungKitaplanungsbereiche(), is(hausFuerKinder.getVerteilungKitaplanungsbereiche()));
        assertThat(loaded.getVerteilungGrundschulsprengel(), is(hausFuerKinder.getVerteilungGrundschulsprengel()));

        final var kinderkrippe =
            (KinderkrippeModel) this.infrastruktureinrichtungService.getInfrastruktureinrichtungById(
                infrastruktureinrichtungRepository
                    .findAll()
                    .stream()
                    .filter(Kinderkrippe.class::isInstance)
                    .findFirst()
                    .orElseThrow()
                    .getId()
            );
        assertThat(kinderkrippe.getVerteilungKitaplanungsbereiche(), is(List.of()));
    }

    @Test
    @Transactional
    void saveInfrastruktureinrichtungHortMitPlatzverteilung()
        throws OptimisticLockingException, EntityNotFoundException, ReportingException
    {
        final var hort = new HortModel();
        hort.setNameEinrichtung("Hort");
        hort.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        hort.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        hort.setSobonRelevant(UncertainBoolean.FALSE);
        hort.setVerteilungGrundschulsprengel(List.of(eintrag("101", 60), eintrag("102", 40)));

        final var saved = this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(hort);
        entityManager.flush();
        entityManager.clear();
        final var loaded = (HortModel) this.infrastruktureinrichtungService.getInfrastruktureinrichtungById(
            saved.getId()
        );

        assertThat(loaded.getVerteilungGrundschulsprengel(), is(hort.getVerteilungGrundschulsprengel()));
    }

    private static PlatzverteilungEintragModel eintrag(final String planungsbereich, final int anteil) {
        final var eintrag = new PlatzverteilungEintragModel();
        eintrag.setPlanungsbereich(planungsbereich);
        eintrag.setAnteil(anteil);
        return eintrag;
    }
}
