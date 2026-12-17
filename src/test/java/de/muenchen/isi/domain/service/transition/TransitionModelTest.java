package de.muenchen.isi.domain.service.transition;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import de.muenchen.isi.IsiBackendApplication;
import de.muenchen.isi.TestConstants;
import de.muenchen.isi.TestData;
import de.muenchen.isi.domain.exception.CalculationException;
import de.muenchen.isi.domain.exception.EntityNotFoundException;
import de.muenchen.isi.domain.exception.OptimisticLockingException;
import de.muenchen.isi.domain.exception.ReportingException;
import de.muenchen.isi.domain.exception.UniqueViolationException;
import de.muenchen.isi.domain.exception.UserRoleNotAllowedException;
import de.muenchen.isi.domain.model.AbfrageModel;
import de.muenchen.isi.domain.model.common.TransitionModel;
import de.muenchen.isi.domain.service.AbfrageService;
import de.muenchen.isi.domain.service.AbfrageStatusService;
import de.muenchen.isi.domain.service.calculation.CalculationService;
import de.muenchen.isi.domain.service.etlInterface.EtlInterfaceService;
import de.muenchen.isi.domain.service.reporting.ReportingdataTransferService;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusAbfrage;
import de.muenchen.isi.infrastructure.repository.AbfrageRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = { IsiBackendApplication.class }, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(profiles = { TestConstants.SPRING_UNIT_TEST_PROFILE, TestConstants.SPRING_NO_SECURITY_PROFILE })
@MockitoSettings(strictness = Strictness.LENIENT)
@ContextConfiguration
public class TransitionModelTest {

    @Autowired
    private AbfrageService abfrageService;

    @Autowired
    private AbfrageStatusService abfrageStatusService;

    @Autowired
    private AbfrageRepository abfrageRepository;

    @MockitoBean
    private CalculationService calculationService;

    @MockitoBean
    private ReportingdataTransferService reportingdataTransferService;

    @MockitoBean
    private EtlInterfaceService etlInterfaceService;

    @BeforeEach
    public void beforeEach() {
        this.abfrageRepository.deleteAll();
    }

    @Test
    void statusAenderungEntityNotFoundExcpetion() {
        final var uuid = UUID.randomUUID();
        Assertions.assertThrows(EntityNotFoundException.class, () ->
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid)
        );
    }

    @Test
    @Transactional
    @MockCustomUser
    void possibleTransitionsAngelegtAndRoleAdmin()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ANGELEGT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        TransitionModel expected = new TransitionModel();
        expected.setIndex(1);
        expected.setButtonName("FREIGABE");
        expected.setUrl("freigabe");
        expected.setDialogText("Die Abfrage wird zur weiteren Bearbeitung freigegeben.");

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(expected));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "sachbearbeitung" })
    void possibleTransitionsAngelegtAndRoleSachbearbeitung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ANGELEGT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "abfrageerstellung" })
    void possibleTransitionsAngelegtAndRoleAbfrageerstellung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ANGELEGT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        TransitionModel expected = new TransitionModel();
        expected.setIndex(1);
        expected.setButtonName("FREIGABE");
        expected.setUrl("freigabe");
        expected.setDialogText("Die Abfrage wird zur weiteren Bearbeitung freigegeben.");

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(expected));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "anwender" })
    void possibleTransitionsAngelegtAndRoleAnwender()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ANGELEGT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        Assertions.assertThrows(UserRoleNotAllowedException.class, () ->
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid)
        );
    }

    @Test
    @Transactional
    @MockCustomUser
    void possibleTransitionsUebermitteltZurBearbeitungAndRoleAdmin()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.UEBERMITTELT_ZUR_BEARBEITUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(2);
        firstPossibleTransition.setButtonName("IN BEARBEITUNG SETZEN");
        firstPossibleTransition.setUrl("in-bearbeitung-setzen");
        firstPossibleTransition.setDialogText("Die Abfrage befindet sich in der Bearbeitung.");
        expected.add(firstPossibleTransition);

        TransitionModel secondPossibleTransition = new TransitionModel();
        secondPossibleTransition.setIndex(3);
        secondPossibleTransition.setButtonName("STORNIEREN");
        secondPossibleTransition.setUrl("abbrechen");
        secondPossibleTransition.setDialogText("Die Abfrage wird widerrufen und dadurch die Bearbeitung beendet.");

        expected.add(secondPossibleTransition);

        TransitionModel thirdPossibleTransition = new TransitionModel();
        thirdPossibleTransition.setIndex(4);
        thirdPossibleTransition.setButtonName("ZURÜCK AN ABFRAGEERSTELLUNG");
        thirdPossibleTransition.setUrl("zurueck-an-abfrageerstellung");
        thirdPossibleTransition.setDialogText("Die Abfrage wird an die Abfrageerstellung zurückgegeben.");

        expected.add(thirdPossibleTransition);

        assertThat(possibleTransitions.size(), is(3));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
        assertThat(possibleTransitions.get(1), is(secondPossibleTransition));
        assertThat(possibleTransitions.get(2), is(thirdPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "sachbearbeitung" })
    void possibleTransitionsUebermitteltZurBearbeitungAndRoleSachbearbeitung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.UEBERMITTELT_ZUR_BEARBEITUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(2);
        firstPossibleTransition.setButtonName("IN BEARBEITUNG SETZEN");
        firstPossibleTransition.setUrl("in-bearbeitung-setzen");
        firstPossibleTransition.setDialogText("Die Abfrage befindet sich in der Bearbeitung.");

        expected.add(firstPossibleTransition);

        TransitionModel secondPossibleTransition = new TransitionModel();
        secondPossibleTransition.setIndex(3);
        secondPossibleTransition.setButtonName("STORNIEREN");
        secondPossibleTransition.setUrl("abbrechen");
        secondPossibleTransition.setDialogText("Die Abfrage wird widerrufen und dadurch die Bearbeitung beendet.");

        expected.add(secondPossibleTransition);

        TransitionModel thirdPossibleTransition = new TransitionModel();
        thirdPossibleTransition.setIndex(4);
        thirdPossibleTransition.setButtonName("ZURÜCK AN ABFRAGEERSTELLUNG");
        thirdPossibleTransition.setUrl("zurueck-an-abfrageerstellung");
        thirdPossibleTransition.setDialogText("Die Abfrage wird an die Abfrageerstellung zurückgegeben.");

        expected.add(thirdPossibleTransition);

        assertThat(possibleTransitions.size(), is(3));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
        assertThat(possibleTransitions.get(1), is(secondPossibleTransition));
        assertThat(possibleTransitions.get(2), is(thirdPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "abfrageerstellung" })
    void possibleTransitionsUebermitteltZurBearbeitungAndRoleAbfrageerstellung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.UEBERMITTELT_ZUR_BEARBEITUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "anwender" })
    void possibleTransitionsUebermitteltZurBearbeitungAndRoleAnwender()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.UEBERMITTELT_ZUR_BEARBEITUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        Assertions.assertThrows(UserRoleNotAllowedException.class, () ->
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid)
        );
    }

    @Test
    @Transactional
    @MockCustomUser
    void possibleTransitionsStartBearbeitungAndRoleAdmin()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(3);
        firstPossibleTransition.setButtonName("STORNIEREN");
        firstPossibleTransition.setUrl("abbrechen");
        firstPossibleTransition.setDialogText("Die Abfrage wird widerrufen und dadurch die Bearbeitung beendet.");

        expected.add(firstPossibleTransition);

        TransitionModel secondPossibleTransition = new TransitionModel();
        secondPossibleTransition.setIndex(4);
        secondPossibleTransition.setButtonName("ZURÜCK AN ABFRAGEERSTELLUNG");
        secondPossibleTransition.setUrl("zurueck-an-abfrageerstellung");
        secondPossibleTransition.setDialogText("Die Abfrage wird an die Abfrageerstellung zurückgegeben.");

        expected.add(secondPossibleTransition);

        TransitionModel thirdPossibleTransition = new TransitionModel();
        thirdPossibleTransition.setIndex(5);
        thirdPossibleTransition.setButtonName("ABFRAGE SCHLIEßEN");
        thirdPossibleTransition.setUrl("erledigt-ohne-fachreferat");
        thirdPossibleTransition.setDialogText("Die Abfrage wird abgeschlossen.");

        expected.add(thirdPossibleTransition);

        TransitionModel fourthPossibleTransition = new TransitionModel();
        fourthPossibleTransition.setIndex(6);
        fourthPossibleTransition.setButtonName("AN FACHREFERATE");
        fourthPossibleTransition.setUrl("verschicken-der-stellungnahme");
        fourthPossibleTransition.setDialogText("Die Abfrage wird zur weiteren Bearbeitung weitergeleitet.");

        expected.add(fourthPossibleTransition);

        assertThat(possibleTransitions.size(), is(4));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
        assertThat(possibleTransitions.get(1), is(secondPossibleTransition));
        assertThat(possibleTransitions.get(2), is(thirdPossibleTransition));
        assertThat(possibleTransitions.get(3), is(fourthPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "sachbearbeitung" })
    void possibleTransitionsStartBearbeitungAndRoleSachbearbeitung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(3);
        firstPossibleTransition.setButtonName("STORNIEREN");
        firstPossibleTransition.setUrl("abbrechen");
        firstPossibleTransition.setDialogText("Die Abfrage wird widerrufen und dadurch die Bearbeitung beendet.");

        expected.add(firstPossibleTransition);

        TransitionModel secondPossibleTransition = new TransitionModel();
        secondPossibleTransition.setIndex(4);
        secondPossibleTransition.setButtonName("ZURÜCK AN ABFRAGEERSTELLUNG");
        secondPossibleTransition.setUrl("zurueck-an-abfrageerstellung");
        secondPossibleTransition.setDialogText("Die Abfrage wird an die Abfrageerstellung zurückgegeben.");

        expected.add(secondPossibleTransition);

        TransitionModel thirdPossibleTransition = new TransitionModel();
        thirdPossibleTransition.setIndex(5);
        thirdPossibleTransition.setButtonName("ABFRAGE SCHLIEßEN");
        thirdPossibleTransition.setUrl("erledigt-ohne-fachreferat");
        thirdPossibleTransition.setDialogText("Die Abfrage wird abgeschlossen.");
        expected.add(thirdPossibleTransition);

        TransitionModel fourthPossibleTransition = new TransitionModel();
        fourthPossibleTransition.setIndex(6);
        fourthPossibleTransition.setButtonName("AN FACHREFERATE");
        fourthPossibleTransition.setUrl("verschicken-der-stellungnahme");
        fourthPossibleTransition.setDialogText("Die Abfrage wird zur weiteren Bearbeitung weitergeleitet.");

        expected.add(fourthPossibleTransition);

        assertThat(possibleTransitions.size(), is(4));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
        assertThat(possibleTransitions.get(1), is(secondPossibleTransition));
        assertThat(possibleTransitions.get(2), is(thirdPossibleTransition));
        assertThat(possibleTransitions.get(3), is(fourthPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "abfrageerstellung" })
    void possibleTransitionsStartBearbeitungAndRoleAbfrageerstellung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "anwender" })
    void possibleTransitionsStartBearbeitungAndRoleAnwender()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.START_BEARBEITUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        Assertions.assertThrows(UserRoleNotAllowedException.class, () ->
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid)
        );
    }

    @Test
    @Transactional
    @MockCustomUser
    void possibleTransitionsBearbeitungFachreferateAndRoleAdmin()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(3);
        firstPossibleTransition.setButtonName("STORNIEREN");
        firstPossibleTransition.setUrl("abbrechen");
        firstPossibleTransition.setDialogText("Die Abfrage wird widerrufen und dadurch die Bearbeitung beendet.");

        expected.add(firstPossibleTransition);

        TransitionModel secondPossibleTransition = new TransitionModel();
        secondPossibleTransition.setIndex(7);
        secondPossibleTransition.setButtonName("ZURÜCK AN SACHBEARBEITUNG");
        secondPossibleTransition.setUrl("zurueck-an-sachbearbeitung");
        secondPossibleTransition.setDialogText("Die Abfrage wird an die Sachbearbeitung zurückgegeben.");

        expected.add(secondPossibleTransition);

        TransitionModel thirdPossibleTransition = new TransitionModel();
        thirdPossibleTransition.setIndex(8);
        thirdPossibleTransition.setButtonName("BEDARF MELDEN");
        thirdPossibleTransition.setUrl("bedarfsmeldung-erfolgt");
        thirdPossibleTransition.setDialogText("Die Bedarfsmeldung der Abfrage ist erfolgt.");

        expected.add(thirdPossibleTransition);

        assertThat(possibleTransitions.size(), is(3));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
        assertThat(possibleTransitions.get(1), is(secondPossibleTransition));
        assertThat(possibleTransitions.get(2), is(thirdPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "sachbearbeitung" })
    void possibleTransitionsEinpflegenBedarfsmeldungAndRoleSachbearbeitung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(3);
        firstPossibleTransition.setButtonName("STORNIEREN");
        firstPossibleTransition.setUrl("abbrechen");
        firstPossibleTransition.setDialogText("Die Abfrage wird widerrufen und dadurch die Bearbeitung beendet.");

        expected.add(firstPossibleTransition);

        TransitionModel secondPossibleTransition = new TransitionModel();
        secondPossibleTransition.setIndex(7);
        secondPossibleTransition.setButtonName("ZURÜCK AN SACHBEARBEITUNG");
        secondPossibleTransition.setUrl("zurueck-an-sachbearbeitung");
        secondPossibleTransition.setDialogText("Die Abfrage wird an die Sachbearbeitung zurückgegeben.");
        expected.add(secondPossibleTransition);

        TransitionModel thirdPossibleTransition = new TransitionModel();
        thirdPossibleTransition.setIndex(8);
        thirdPossibleTransition.setButtonName("BEDARF MELDEN");
        thirdPossibleTransition.setUrl("bedarfsmeldung-erfolgt");
        thirdPossibleTransition.setDialogText("Die Bedarfsmeldung der Abfrage ist erfolgt.");

        expected.add(thirdPossibleTransition);

        assertThat(possibleTransitions.size(), is(3));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
        assertThat(possibleTransitions.get(1), is(secondPossibleTransition));
        assertThat(possibleTransitions.get(2), is(thirdPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "abfrageerstellung" })
    void possibleTransitionsEinpflegenBedarfsmeldungAndRoleAbfrageerstellung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "anwender" })
    void possibleTransitionsEinpflegenBedarfsmeldungAndRoleAnwender()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.EINPFLEGEN_BEDARFSMELDUNG);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        Assertions.assertThrows(UserRoleNotAllowedException.class, () ->
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid)
        );
    }

    @Test
    @Transactional
    @MockCustomUser
    void possibleTransitionsEinplanungBedarfeAndRoleAdmin()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.EINPLANUNG_BEDARFE);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(3);
        firstPossibleTransition.setButtonName("STORNIEREN");
        firstPossibleTransition.setUrl("abbrechen");
        firstPossibleTransition.setDialogText("Die Abfrage wird widerrufen und dadurch die Bearbeitung beendet.");

        expected.add(firstPossibleTransition);

        TransitionModel secondPossibleTransition = new TransitionModel();
        secondPossibleTransition.setIndex(9);
        secondPossibleTransition.setButtonName("ABFRAGE ABSCHLIESSEN");
        secondPossibleTransition.setUrl("erledigt-mit-fachreferat");
        secondPossibleTransition.setDialogText("Die Abfrage wird abgeschlossen.");

        expected.add(secondPossibleTransition);

        assertThat(possibleTransitions.size(), is(2));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
        assertThat(possibleTransitions.get(1), is(secondPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "sachbearbeitung" })
    void possibleTransitionsEinplanungBedarfeAndRoleSachbearbeitung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.EINPLANUNG_BEDARFE);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(3);
        firstPossibleTransition.setButtonName("STORNIEREN");
        firstPossibleTransition.setUrl("abbrechen");
        firstPossibleTransition.setDialogText("Die Abfrage wird widerrufen und dadurch die Bearbeitung beendet.");

        expected.add(firstPossibleTransition);

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "abfrageerstellung" })
    void possibleTransitionsEinplanungBedarfeAndRoleAbfrageerstellung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.EINPLANUNG_BEDARFE);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(9);
        firstPossibleTransition.setButtonName("ABFRAGE ABSCHLIESSEN");
        firstPossibleTransition.setUrl("erledigt-mit-fachreferat");
        firstPossibleTransition.setDialogText("Die Abfrage wird abgeschlossen.");

        expected.add(firstPossibleTransition);

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "anwender" })
    void possibleTransitionsEinplanungBedarfeAndRoleAnwender()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.EINPLANUNG_BEDARFE);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        Assertions.assertThrows(UserRoleNotAllowedException.class, () ->
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid)
        );
    }

    @Test
    @Transactional
    @MockCustomUser
    void possibleTransitionsErledigtMitFachreferateRoleAdmin()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ERLEDIGT_MIT_FACHREFERAT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(10);
        firstPossibleTransition.setButtonName("ERNEUTE BEARBEITUNG");
        firstPossibleTransition.setUrl("erneute-bearbeitung-sachbearbeitung");
        firstPossibleTransition.setDialogText(
            "Die Abfrage wird an die Sachbearbeitung zur Bearbeitung zurückgesendet."
        );
        expected.add(firstPossibleTransition);

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser
    void possibleTransitionsErledigtOhneFachreferateRoleAdmin()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ERLEDIGT_OHNE_FACHREFERAT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(10);
        firstPossibleTransition.setButtonName("ERNEUTE BEARBEITUNG");
        firstPossibleTransition.setUrl("erneute-bearbeitung-sachbearbeitung");
        firstPossibleTransition.setDialogText(
            "Die Abfrage wird an die Sachbearbeitung zur Bearbeitung zurückgesendet."
        );
        expected.add(firstPossibleTransition);

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "sachbearbeitung" })
    void possibleTransitionsErledigtMitFachRoleSachbearbeitung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ERLEDIGT_MIT_FACHREFERAT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(10);
        firstPossibleTransition.setButtonName("ERNEUTE BEARBEITUNG");
        firstPossibleTransition.setUrl("erneute-bearbeitung-sachbearbeitung");
        firstPossibleTransition.setDialogText(
            "Die Abfrage wird an die Sachbearbeitung zur Bearbeitung zurückgesendet."
        );
        expected.add(firstPossibleTransition);

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "sachbearbeitung" })
    void possibleTransitionsErledigtOhneFachreferatRoleSachbearbeitung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ERLEDIGT_OHNE_FACHREFERAT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        List<TransitionModel> expected = new ArrayList<>();

        TransitionModel firstPossibleTransition = new TransitionModel();
        firstPossibleTransition.setIndex(10);
        firstPossibleTransition.setButtonName("ERNEUTE BEARBEITUNG");
        firstPossibleTransition.setUrl("erneute-bearbeitung-sachbearbeitung");
        firstPossibleTransition.setDialogText(
            "Die Abfrage wird an die Sachbearbeitung zur Bearbeitung zurückgesendet."
        );
        expected.add(firstPossibleTransition);

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(firstPossibleTransition));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "abfrageerstellung" })
    void possibleTransitionsErledigtOhneFachreferatRoleAbfrageerstellung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ERLEDIGT_OHNE_FACHREFERAT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "abfrageerstellung" })
    void possibleTransitionsErledigtMitFachreferatRoleAbfrageerstellung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ERLEDIGT_MIT_FACHREFERAT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "anwender" })
    void possibleTransitionsErledigtOhneFachreferateRoleAnwender()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ERLEDIGT_OHNE_FACHREFERAT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "anwender" })
    void possibleTransitionsErledigtMitFachreferateRoleAnwender()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        AbfrageModel abfrage = TestData.createBauleitplanverfahrenModel();
        abfrage = this.abfrageService.save(abfrage);
        abfrage.setStatusAbfrage(StatusAbfrage.ERLEDIGT_MIT_FACHREFERAT);
        abfrage = this.abfrageService.save(abfrage);

        final var uuid = abfrage.getId();
        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser
    void possibleTransitionsAbbruchRoleAdmin()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        final var uuid = this.createAbfrageWithStatus(StatusAbfrage.ABBRUCH);

        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(this.createTransitionErneuteBearbeitung()));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "sachbearbeitung" })
    void possibleTransitionsAbbruchRoleSachbearbeitung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        final var uuid = this.createAbfrageWithStatus(StatusAbfrage.ABBRUCH);

        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(1));
        assertThat(possibleTransitions.get(0), is(this.createTransitionErneuteBearbeitung()));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "abfrageerstellung" })
    void possibleTransitionsAbbruchRoleAbfrageerstellung()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        final var uuid = this.createAbfrageWithStatus(StatusAbfrage.ABBRUCH);

        List<TransitionModel> possibleTransitions =
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid);

        assertThat(possibleTransitions.size(), is(0));
    }

    @Test
    @Transactional
    @MockCustomUser(roles = { "anwender" })
    void possibleTransitionsAbbruchRoleAnwender()
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException,
            UserRoleNotAllowedException
    {
        final var uuid = this.createAbfrageWithStatus(StatusAbfrage.ABBRUCH);

        Assertions.assertThrows(UserRoleNotAllowedException.class, () ->
            this.abfrageStatusService.getStatusAbfrageEventsBasedOnStateAndAuthorities(uuid)
        );
    }

    private UUID createAbfrageWithStatus(final StatusAbfrage statusAbfrage)
        throws
            UniqueViolationException,
            OptimisticLockingException,
            EntityNotFoundException,
            CalculationException,
            ReportingException
    {
        AbfrageModel abfrage = this.abfrageService.save(TestData.createBauleitplanverfahrenModel());
        abfrage.setStatusAbfrage(statusAbfrage);
        return this.abfrageService.save(abfrage).getId();
    }

    private TransitionModel createTransitionErneuteBearbeitung() {
        final TransitionModel transition = new TransitionModel();
        transition.setIndex(10);
        transition.setButtonName("ERNEUTE BEARBEITUNG");
        transition.setUrl("erneute-bearbeitung-sachbearbeitung");
        transition.setDialogText("Die Abfrage wird an die Sachbearbeitung zur Bearbeitung zurückgesendet.");
        return transition;
    }
}
