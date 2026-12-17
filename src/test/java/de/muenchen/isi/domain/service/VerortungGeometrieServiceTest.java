package de.muenchen.isi.domain.service;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.muenchen.isi.IsiBackendApplication;
import de.muenchen.isi.TestConstants;
import de.muenchen.isi.domain.exception.InvalidGeometrieException;
import de.muenchen.isi.domain.model.BauvorhabenModel;
import de.muenchen.isi.domain.model.common.FlurstueckModel;
import de.muenchen.isi.domain.model.common.GemarkungModel;
import de.muenchen.isi.domain.model.common.MultiPolygonGeometryModel;
import de.muenchen.isi.domain.model.common.StadtbezirkModel;
import de.muenchen.isi.domain.model.common.VerortungMultiPolygonModel;
import de.muenchen.isi.infrastructure.entity.common.VerortungGeometrie;
import de.muenchen.isi.infrastructure.repository.common.VerortungGeometrieRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = { IsiBackendApplication.class }, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(profiles = { TestConstants.SPRING_UNIT_TEST_PROFILE, TestConstants.SPRING_NO_SECURITY_PROFILE })
@Transactional
class VerortungGeometrieServiceTest {

    @Autowired
    private VerortungGeometrieService verortungGeometrieService;

    @Autowired
    private VerortungGeometrieRepository verortungGeometrieRepository;

    @Autowired
    private EntityManager entityManager;

    private Statistics statistics;

    @BeforeEach
    void beforeEach() {
        statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
    }

    @Test
    void synchronizeGeometrieCreatesGeometrie() {
        final var id = UUID.randomUUID();

        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();

        final var geometrie = verortungGeometrieRepository.findById(id).orElseThrow();
        assertThat(geometrie.getUmgriff().getSRID(), is(4326));
        assertThat(geometrie.getGeometrieHash(), is(notNullValue()));
        assertThat(geometrie.getFlurstuecke().size(), is(2));
    }

    @Test
    void synchronizeGeometrieDoesNotWriteUnchangedGeometrie() {
        final var id = UUID.randomUUID();
        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();
        statistics.clear();

        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();

        assertThat(statistics.getEntityStatistics(VerortungGeometrie.class.getName()).getUpdateCount(), is(0L));
        assertThat(statistics.getEntityStatistics(VerortungGeometrie.class.getName()).getInsertCount(), is(0L));
    }

    @Test
    void synchronizeGeometrieWritesChangedGeometrie() {
        final var id = UUID.randomUUID();
        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();
        final var hashBefore = verortungGeometrieRepository.findById(id).orElseThrow().getGeometrieHash();
        flushAndClear();

        verortungGeometrieService.synchronizeGeometrie(id, verortung(12.0));
        flushAndClear();

        final var geometrie = verortungGeometrieRepository.findById(id).orElseThrow();
        assertThat(geometrie.getGeometrieHash().equals(hashBefore), is(false));
        assertThat(geometrie.getUmgriff().getCoordinate().getX(), is(12.0));
        assertThat(geometrie.getFlurstuecke().size(), is(2));
    }

    @Test
    void synchronizeGeometrieWithoutUmgriffLeavesGeometrieUntouchedAndDoesNotLoadIt() {
        final var id = UUID.randomUUID();
        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();
        statistics.clear();

        verortungGeometrieService.synchronizeGeometrie(id, new VerortungMultiPolygonModel());
        flushAndClear();

        assertThat(statistics.getEntityStatistics(VerortungGeometrie.class.getName()).getLoadCount(), is(0L));
        assertThat(verortungGeometrieRepository.findById(id).isPresent(), is(true));
    }

    @Test
    void synchronizeGeometrieWithoutVerortungDeletesGeometrie() {
        final var id = UUID.randomUUID();
        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();

        verortungGeometrieService.synchronizeGeometrie(id, null);
        flushAndClear();

        assertThat(verortungGeometrieRepository.findById(id).isPresent(), is(false));
    }

    @Test
    void synchronizeGeometrieSkipsFlurstueckWithoutPolygon() {
        final var id = UUID.randomUUID();
        final var verortung = verortung(11.0);
        final var withoutPolygon = new FlurstueckModel();
        withoutPolygon.setNummer("ohne");
        withoutPolygon.setGemarkungNummer(BigDecimal.valueOf(1900));
        final var gemarkung = new GemarkungModel();
        gemarkung.setNummer(BigDecimal.valueOf(1901));
        gemarkung.setFlurstuecke(Set.of(withoutPolygon));
        verortung.setGemarkungen(Set.of(verortung.getGemarkungen().iterator().next(), gemarkung));

        verortungGeometrieService.synchronizeGeometrie(id, verortung);
        flushAndClear();

        assertThat(verortungGeometrieRepository.findById(id).orElseThrow().getFlurstuecke().size(), is(2));
    }

    @Test
    void fillGeometrieSetsUmgriffAndFlurstueckPolygons() {
        final var id = UUID.randomUUID();
        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();

        // So kommt das Model aus der Datenbank: Sachdaten vorhanden, keine Polygone.
        final var loaded = verortung(11.0);
        loaded.setMultiPolygon(null);
        loaded.getGemarkungen().forEach(g -> g.getFlurstuecke().forEach(f -> f.setMultiPolygon(null)));
        final var bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setVerortung(loaded);

        verortungGeometrieService.fillGeometrie(id, bauvorhaben);

        assertThat(loaded.getMultiPolygon().getCoordinates().get(0).get(0).get(0).get(0).doubleValue(), is(11.0));
        final var flurstuecke = loaded.getGemarkungen().iterator().next().getFlurstuecke();
        assertThat(flurstuecke.size(), is(2));
        flurstuecke.forEach(flurstueck -> assertThat(flurstueck.getMultiPolygon(), is(notNullValue())));
        // Die Mengen wurden nach dem Ändern neu aufgebaut, contains findet die Elemente weiterhin.
        flurstuecke.forEach(flurstueck -> assertThat(flurstuecke.contains(flurstueck), is(true)));
        assertThat(loaded.getStadtbezirke().iterator().next().getMultiPolygon(), is(nullValue()));
    }

    @Test
    void missingAndEmptyFlurstueckNummerStaySeparate() {
        final var id = UUID.randomUUID();
        final var verortung = verortung(11.0);
        verortung.setGemarkungen(Set.of(gemarkungWithNummern(11.0, 12.0)));

        verortungGeometrieService.synchronizeGeometrie(id, verortung);
        flushAndClear();

        assertThat(verortungGeometrieRepository.findById(id).orElseThrow().getFlurstuecke().size(), is(2));

        final var loaded = verortung(11.0);
        loaded.setMultiPolygon(null);
        loaded.setGemarkungen(Set.of(gemarkungWithNummern(null, null)));
        final var bauvorhaben = new BauvorhabenModel();
        bauvorhaben.setVerortung(loaded);

        verortungGeometrieService.fillGeometrie(id, bauvorhaben);

        for (final var flurstueck : loaded.getGemarkungen().iterator().next().getFlurstuecke()) {
            final var x = flurstueck.getMultiPolygon().getCoordinates().get(0).get(0).get(0).get(0).doubleValue();
            assertThat(x, is(flurstueck.getNummer() == null ? 11.0 : 12.0));
        }
    }

    @Test
    void duplicateFlurstueckWithSamePolygonIsMerged() {
        final var id = UUID.randomUUID();
        final var verortung = verortung(11.0);
        verortung.setGemarkungen(Set.of(gemarkungWithDuplicateFlurstueck(square(11.0), shiftedSquare(11.0))));

        verortungGeometrieService.synchronizeGeometrie(id, verortung);
        flushAndClear();

        assertThat(verortungGeometrieRepository.findById(id).orElseThrow().getFlurstuecke().size(), is(1));
    }

    @Test
    void duplicateFlurstueckWithDifferentPolygonsIsRejected() {
        final var id = UUID.randomUUID();
        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();
        final var verortung = verortung(11.0);
        verortung.setGemarkungen(Set.of(gemarkungWithDuplicateFlurstueck(square(11.0), square(12.0))));

        final var exception = assertThrows(InvalidGeometrieException.class, () ->
            verortungGeometrieService.synchronizeGeometrie(id, verortung)
        );

        assertThat(exception.getMessage(), containsString("Flurstück 7 der Gemarkung 1900"));
        flushAndClear();
        // Die gespeicherten Flurstücke bleiben unverändert.
        assertThat(verortungGeometrieRepository.findById(id).orElseThrow().getFlurstuecke().size(), is(2));
    }

    @Test
    void fillGeometrieWithoutVerortungOrGeometrieChangesNothing() {
        final var withoutVerortung = new BauvorhabenModel();
        verortungGeometrieService.fillGeometrie(UUID.randomUUID(), withoutVerortung);
        assertThat(withoutVerortung.getVerortung(), is(nullValue()));

        final var withoutGeometrie = new BauvorhabenModel();
        withoutGeometrie.setVerortung(new VerortungMultiPolygonModel());
        verortungGeometrieService.fillGeometrie(UUID.randomUUID(), withoutGeometrie);
        assertThat(withoutGeometrie.getVerortung().getMultiPolygon(), is(nullValue()));
    }

    @Test
    void findUmgriffeReturnsOnlyExisting() {
        final var id = UUID.randomUUID();
        verortungGeometrieService.synchronizeGeometrie(id, verortung(11.0));
        flushAndClear();

        final var umgriffe = verortungGeometrieService.findUmgriffe(List.of(id, UUID.randomUUID()));

        assertThat(umgriffe.size(), is(1));
        assertThat(umgriffe.get(id), is(notNullValue()));
        assertThat(verortungGeometrieService.findUmgriffe(List.of()).isEmpty(), is(true));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private static VerortungMultiPolygonModel verortung(final double x) {
        final var withNenner = new FlurstueckModel();
        withNenner.setNummer("1900/2");
        withNenner.setZaehler(1900L);
        withNenner.setNenner(2L);
        withNenner.setGemarkungNummer(BigDecimal.valueOf(1900));
        withNenner.setMultiPolygon(square(x));
        final var withoutNenner = new FlurstueckModel();
        withoutNenner.setNummer("19001");
        withoutNenner.setZaehler(19001L);
        withoutNenner.setMultiPolygon(square(x + 0.5));
        final var gemarkung = new GemarkungModel();
        gemarkung.setNummer(BigDecimal.valueOf(1900));
        gemarkung.setFlurstuecke(Set.of(withNenner, withoutNenner));
        final var stadtbezirk = new StadtbezirkModel();
        stadtbezirk.setNummer("09");
        final var verortung = new VerortungMultiPolygonModel();
        verortung.setMultiPolygon(square(x));
        verortung.setGemarkungen(Set.of(gemarkung));
        verortung.setStadtbezirke(Set.of(stadtbezirk));
        return verortung;
    }

    /** Ein Flurstück ohne Nummer und eines mit leerer Nummer, jeweils mit eigenem Polygon (null: ohne Polygon). */
    private static GemarkungModel gemarkungWithNummern(final Double xWithoutNummer, final Double xEmptyNummer) {
        final var withoutNummer = new FlurstueckModel();
        withoutNummer.setZaehler(1L);
        withoutNummer.setMultiPolygon(xWithoutNummer == null ? null : square(xWithoutNummer));
        final var emptyNummer = new FlurstueckModel();
        emptyNummer.setNummer("");
        emptyNummer.setZaehler(2L);
        emptyNummer.setMultiPolygon(xEmptyNummer == null ? null : square(xEmptyNummer));
        final var gemarkung = new GemarkungModel();
        gemarkung.setNummer(BigDecimal.valueOf(1900));
        gemarkung.setFlurstuecke(Set.of(withoutNummer, emptyNummer));
        return gemarkung;
    }

    /** Dasselbe Flurstück zweimal, einmal mit eigener Gemarkungsnummer, einmal mit der der Gemarkung. */
    private static GemarkungModel gemarkungWithDuplicateFlurstueck(
        final MultiPolygonGeometryModel first,
        final MultiPolygonGeometryModel second
    ) {
        final var withoutGemarkungNummer = new FlurstueckModel();
        withoutGemarkungNummer.setNummer("7");
        withoutGemarkungNummer.setZaehler(7L);
        withoutGemarkungNummer.setMultiPolygon(first);
        final var withGemarkungNummer = new FlurstueckModel();
        withGemarkungNummer.setNummer("7");
        withGemarkungNummer.setZaehler(7L);
        withGemarkungNummer.setGemarkungNummer(BigDecimal.valueOf(1900));
        withGemarkungNummer.setMultiPolygon(second);
        final var gemarkung = new GemarkungModel();
        gemarkung.setNummer(BigDecimal.valueOf(1900));
        gemarkung.setFlurstuecke(Set.of(withoutGemarkungNummer, withGemarkungNummer));
        return gemarkung;
    }

    /** Wie {@link #square(double)}, aber der Ring beginnt an einer anderen Ecke. */
    private static MultiPolygonGeometryModel shiftedSquare(final double x) {
        final var y = 48.0;
        final var model = new MultiPolygonGeometryModel();
        model.setType("MultiPolygon");
        model.setCoordinates(
            List.of(
                List.of(
                    List.of(
                        List.of(BigDecimal.valueOf(x + 0.1), BigDecimal.valueOf(y)),
                        List.of(BigDecimal.valueOf(x + 0.1), BigDecimal.valueOf(y + 0.1)),
                        List.of(BigDecimal.valueOf(x), BigDecimal.valueOf(y)),
                        List.of(BigDecimal.valueOf(x + 0.1), BigDecimal.valueOf(y))
                    )
                )
            )
        );
        return model;
    }

    private static MultiPolygonGeometryModel square(final double x) {
        final var y = 48.0;
        final var model = new MultiPolygonGeometryModel();
        model.setType("MultiPolygon");
        model.setCoordinates(
            List.of(
                List.of(
                    List.of(
                        List.of(BigDecimal.valueOf(x), BigDecimal.valueOf(y)),
                        List.of(BigDecimal.valueOf(x + 0.1), BigDecimal.valueOf(y)),
                        List.of(BigDecimal.valueOf(x + 0.1), BigDecimal.valueOf(y + 0.1)),
                        List.of(BigDecimal.valueOf(x), BigDecimal.valueOf(y))
                    )
                )
            )
        );
        return model;
    }
}
