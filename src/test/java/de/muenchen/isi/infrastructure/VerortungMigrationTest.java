package de.muenchen.isi.infrastructure;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.muenchen.isi.NeedsDB;
import java.util.Objects;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.testcontainers.jdbc.ContainerDatabaseDriver;

/**
 * Prüft V52 und V53 mit Bestandsdaten: Flyway migriert bis V51, die Testdaten kommen im alten Format hinein,
 * danach laufen die Migrationen. Eigene Datenbanken verhindern, dass andere Tests die Daten sehen. Sie liegen im
 * Container der Spring-Tests, damit neben diesem keine weiteren Container starten müssen.
 */
@NeedsDB
class VerortungMigrationTest {

    /** Standardzugang der PostgreSQL-Container von Testcontainers. */
    private static final String CONTAINER_USER = "test";

    private static final String CONTAINER_PASSWORD = "test";

    private static final String BAUVORHABEN = UUID.randomUUID().toString();

    private static final String BAUVORHABEN_ONLY_UMGRIFF = UUID.randomUUID().toString();

    private static final String BAUVORHABEN_WITHOUT_VERORTUNG = UUID.randomUUID().toString();

    private static final String BAUVORHABEN_WITHOUT_UMGRIFF = UUID.randomUUID().toString();

    private static final String ABFRAGE = UUID.randomUUID().toString();

    private static final String EINRICHTUNG = UUID.randomUUID().toString();

    private static final String SQUARE = """
    {"type":"MultiPolygon","coordinates":[[[[11.0,48.0],[11.1,48.0],[11.1,48.1],[11.0,48.1],[11.0,48.0]]]]}""";

    /** Zwei Teilflächen, die erste hat ein Loch. Der geometrische Schwerpunkt läge im Loch. */
    private static final String MULTI_PART = """
    {"type":"MultiPolygon","coordinates":[
      [[[11.0,48.0],[11.1,48.0],[11.1,48.1],[11.0,48.1],[11.0,48.0]],
       [[11.01,48.01],[11.01,48.09],[11.09,48.09],[11.09,48.01],[11.01,48.01]]],
      [[[11.2,48.2],[11.3,48.2],[11.3,48.3],[11.2,48.3],[11.2,48.2]]]]}""";

    private static final String FULL_VERORTUNG = """
    {"multiPolygon":%1$s,
     "centroid":{"type":"Point","coordinates":[1,2]},
     "centroidUtm":{"zone":"32U","east":1,"north":2},
     "stadtbezirke":[{"nummer":"09","name":"Neuhausen","multiPolygon":%2$s}],
     "bezirksteile":[{"nummer":"09.1","multiPolygon":%2$s}],
     "viertel":[{"nummer":"09.1.1","flaecheQm":1000,"multiPolygon":%2$s}],
     "gemarkungen":[{"nummer":1900,"name":"Gemarkung","multiPolygon":%2$s,"flurstuecke":[
        {"nummer":"19001","zaehler":19001,"nenner":null,"gemarkungNummer":1900,"flaecheQm":10,"multiPolygon":%2$s},
        {"nummer":"1900/2","zaehler":1900,"nenner":2,"gemarkungNummer":null,"multiPolygon":%2$s},
        {"nummer":"1900/2","zaehler":1900,"nenner":2,"gemarkungNummer":1900,"flaecheQm":20,"multiPolygon":%2$s}]}],
     "kitaplanungsbereiche":[{"kitaPlb":200,"kitaPlbT":"zwei","multiPolygon":%2$s},{"kitaPlb":100,"kitaPlbT":"eins","multiPolygon":%2$s}],
     "grundschulsprengel":[{"nummer":101,"multiPolygon":%2$s}],
     "mittelschulsprengel":[{"nummer":201,"multiPolygon":%2$s}]}""".formatted(MULTI_PART, SQUARE);

    private static final String ONLY_UMGRIFF = """
    {"multiPolygon":%s,"stadtbezirke":[],"bezirksteile":[],"viertel":[],"gemarkungen":[],
     "kitaplanungsbereiche":[],"grundschulsprengel":[],"mittelschulsprengel":[]}""".formatted(SQUARE);

    private static final String WITHOUT_UMGRIFF = """
    {"multiPolygon":null,"stadtbezirke":[{"nummer":"01","name":"Altstadt","multiPolygon":%s}]}""".formatted(SQUARE);

    private static final String POINT = """
    {"point":{"type":"Point","coordinates":[11.5,48.1]},"pointUtm":{"zone":"32U","east":1,"north":2},
     "stadtbezirke":[{"nummer":"05","name":"Au","multiPolygon":%s}],"viertel":null,"gemarkungen":null}""".formatted(
        SQUARE
    );

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrate() {
        final var dataSource = createDatabase("verortungmigration");
        final var flyway = Flyway.configure()
            .dataSource(dataSource)
            .schemas("isidbuser")
            .locations("classpath:db/migration");
        flyway.target("51").load().migrate();

        jdbc = new JdbcTemplate(dataSource);
        bauvorhaben(BAUVORHABEN, FULL_VERORTUNG);
        bauvorhaben(BAUVORHABEN_ONLY_UMGRIFF, ONLY_UMGRIFF);
        bauvorhaben(BAUVORHABEN_WITHOUT_VERORTUNG, null);
        bauvorhaben(BAUVORHABEN_WITHOUT_UMGRIFF, WITHOUT_UMGRIFF);
        jdbc.update(
            """
            INSERT INTO isidbuser.bauleitplanverfahren (id, name, status_abfrage, sub, frist_bearbeitung, mitzeichnung_beschlussentwurf,
                sobon_relevant, verfahrensstand, start_42_verfahren_datum_unbekannt, verortung)
            VALUES (?, 'Abfrage', 'ANGELEGT', 'test', now(), 'FALSE', 'FALSE', 'VORBEREITUNG_SATZUNGSBESCHLUSS', true, ?::jsonb)""",
            ABFRAGE,
            ONLY_UMGRIFF
        );
        jdbc.update(
            """
            INSERT INTO isidbuser.infrastruktureinrichtung (id, infrastruktureinrichtung_typ, lfd_nr, name_einrichtung, status, anlass_planung, verortung)
            VALUES (?, 'NACHBARSCHAFTSTREFF', 1, 'Einrichtung', 'BESTAND', 'NEUBAU_BEBAUUNGSPLAN', ?::jsonb)""",
            EINRICHTUNG,
            POINT
        );

        Flyway.configure()
            .dataSource(dataSource)
            .schemas("isidbuser")
            .locations("classpath:db/migration")
            .load()
            .migrate();
    }

    private static void bauvorhaben(final String id, final String verortung) {
        bauvorhaben(jdbc, id, verortung);
    }

    private static String verortung(final String table, final String id) {
        return jdbc.queryForObject(
            "SELECT verortung::text FROM isidbuser." + table + " WHERE id = ?",
            String.class,
            id
        );
    }

    private static Long queryLong(final String sql, final Object... parameter) {
        return jdbc.queryForObject(sql, Long.class, parameter);
    }

    @Test
    void umgriffKeepsHolesAndParts() {
        assertThat(
            queryLong("SELECT ST_NumGeometries(umgriff) FROM isidbuser.verortung_geometrie WHERE id = ?", BAUVORHABEN),
            is(2L)
        );
        assertThat(
            queryLong(
                "SELECT ST_NRings(ST_GeometryN(umgriff, 1)) FROM isidbuser.verortung_geometrie WHERE id = ?",
                BAUVORHABEN
            ),
            is(2L)
        );
    }

    @Test
    void flurstueckeAreMigratedAndDuplicatesMerged() {
        assertThat(
            queryLong(
                "SELECT count(*) FROM isidbuser.verortung_flurstueck WHERE verortung_geometrie_id = ?",
                BAUVORHABEN
            ),
            is(2L)
        );
        // Ohne eigene Gemarkungsnummer gilt die der Gemarkung, ohne Nenner bleibt die Nummer der Schlüssel.
        assertThat(
            queryLong(
                "SELECT count(*) FROM isidbuser.verortung_flurstueck WHERE verortung_geometrie_id = ? AND gemarkung_nummer = 1900 AND nummer IN ('19001', '1900/2')",
                BAUVORHABEN
            ),
            is(2L)
        );
    }

    @Test
    void jsonbContainsNoPolygonButAllOtherData() {
        final var verortung = verortung("bauvorhaben", BAUVORHABEN);
        assertThat(verortung, not(containsString("multiPolygon")));
        assertThat(verortung, containsString("\"name\": \"Neuhausen\""));
        assertThat(verortung, containsString("\"nummer\": \"09.1.1\""));
        assertThat(verortung, containsString("\"flaecheQm\": 20"));
        assertThat(verortung, containsString("\"nummer\": 201"));
        assertThat(verortung("bauleitplanverfahren", ABFRAGE), not(containsString("multiPolygon")));
    }

    @Test
    void centroidIsInsideAreaEvenWithHole() {
        assertThat(
            queryLong(
                """
                SELECT count(*) FROM isidbuser.bauvorhaben b JOIN isidbuser.verortung_geometrie g ON g.id = b.id
                WHERE ST_Contains(g.umgriff, ST_SetSRID(ST_GeomFromGeoJSON(b.verortung -> 'centroid'), 4326))"""
            ),
            is(2L)
        );
        assertThat(
            jdbc.queryForObject(
                "SELECT verortung -> 'centroidUtm' ->> 'zone' FROM isidbuser.bauvorhaben WHERE id = ?",
                String.class,
                BAUVORHABEN
            ),
            is("32U")
        );
        // Der alte Platzhalter-Schwerpunkt ist überschrieben.
        assertThat(
            queryLong(
                "SELECT ((verortung -> 'centroidUtm' ->> 'east')::numeric)::bigint FROM isidbuser.bauvorhaben WHERE id = ?",
                BAUVORHABEN
            ) > 1000,
            is(true)
        );
    }

    @Test
    void kitaplanungsbereicheAreSorted() {
        assertThat(
            jdbc.queryForObject(
                "SELECT verortung -> 'kitaplanungsbereiche' -> 0 ->> 'kitaPlbT' FROM isidbuser.bauvorhaben WHERE id = ?",
                String.class,
                BAUVORHABEN
            ),
            is("eins")
        );
    }

    @Test
    void withoutVerortungStaysEmpty() {
        assertThat(verortung("bauvorhaben", BAUVORHABEN_WITHOUT_VERORTUNG), is(nullValue()));
        assertThat(
            queryLong("SELECT count(*) FROM isidbuser.verortung_geometrie WHERE id = ?", BAUVORHABEN_WITHOUT_VERORTUNG),
            is(0L)
        );
    }

    @Test
    void withoutUmgriffNoGeometrieButSlimGebiete() {
        assertThat(
            queryLong("SELECT count(*) FROM isidbuser.verortung_geometrie WHERE id = ?", BAUVORHABEN_WITHOUT_UMGRIFF),
            is(0L)
        );
        final var verortung = verortung("bauvorhaben", BAUVORHABEN_WITHOUT_UMGRIFF);
        assertThat(verortung, not(containsString("multiPolygon")));
        assertThat(verortung, containsString("Altstadt"));
    }

    @Test
    void onlyUmgriffGetsGeometrieAndCentroid() {
        assertThat(
            queryLong("SELECT count(*) FROM isidbuser.verortung_geometrie WHERE id = ?", BAUVORHABEN_ONLY_UMGRIFF),
            is(1L)
        );
        assertThat(verortung("bauvorhaben", BAUVORHABEN_ONLY_UMGRIFF), containsString("centroid"));
    }

    @Test
    void einrichtungKeepsPointAndGetsNoGeometrie() {
        final var verortung = verortung("infrastruktureinrichtung", EINRICHTUNG);
        assertThat(verortung, not(containsString("multiPolygon")));
        assertThat(verortung, containsString("\"coordinates\": [11.5, 48.1]"));
        assertThat(verortung, containsString("\"name\": \"Au\""));
        // Werte, die keine Liste sind, bleiben unverändert.
        assertThat(verortung, containsString("\"viertel\": null"));
        assertThat(verortung, not(containsString("centroid")));
        assertThat(queryLong("SELECT count(*) FROM isidbuser.verortung_geometrie WHERE id = ?", EINRICHTUNG), is(0L));
    }

    @Test
    void geometrieIsDeletedWithOwner() {
        final var id = UUID.randomUUID().toString();
        bauvorhaben(id, null);
        jdbc.update(
            "INSERT INTO isidbuser.verortung_geometrie (id, umgriff) VALUES (?, ST_GeomFromText('MULTIPOLYGON(((11 48,11.1 48,11.1 48.1,11 48)))', 4326))",
            id
        );
        jdbc.update(
            "INSERT INTO isidbuser.verortung_flurstueck (verortung_geometrie_id, nummer, geometrie) SELECT id, '1', umgriff FROM isidbuser.verortung_geometrie WHERE id = ?",
            id
        );

        jdbc.update("DELETE FROM isidbuser.bauvorhaben WHERE id = ?", id);

        assertThat(queryLong("SELECT count(*) FROM isidbuser.verortung_geometrie WHERE id = ?", id), is(0L));
        assertThat(
            queryLong("SELECT count(*) FROM isidbuser.verortung_flurstueck WHERE verortung_geometrie_id = ?", id),
            is(0L)
        );
    }

    /**
     * PostGIS überspringt leere Positionen stillschweigend, liest eine Ordinate, die keine Zahl ist, als 0 und bricht
     * bei falscher Verschachtelung ohne Angabe des Eigentümers ab. V52 bricht deshalb vorab ab und nennt die
     * betroffenen Eigentümer. Eigene Datenbank, weil die Migration scheitert.
     */
    @Test
    void invalidCoordinatesAbortWithAffectedIds() {
        final var database = databaseUpToV50("verortungmigrationkoordinaten");
        final var emptyPosition = UUID.randomUUID().toString();
        final var oneOrdinate = UUID.randomUUID().toString();
        final var ordinateNull = UUID.randomUUID().toString();
        final var ordinateText = UUID.randomUUID().toString();
        final var ringNull = UUID.randomUUID().toString();
        final var valid = UUID.randomUUID().toString();
        bauvorhaben(database, emptyPosition, umgriff("[[[[11.0,48.0],[],[11.1,48.1],[11.0,48.1],[11.0,48.0]]]]"));
        bauvorhaben(
            database,
            oneOrdinate,
            """
            {"multiPolygon":%s,"gemarkungen":[{"nummer":1900,"flurstuecke":[{"nummer":"1","multiPolygon":
              {"type":"MultiPolygon","coordinates":[[[[11.0,48.0],[11.1],[11.1,48.1],[11.0,48.0]]]]}}]}]}""".formatted(
                SQUARE
            )
        );
        bauvorhaben(database, ordinateNull, umgriff("[[[[11.0,48.0],[11.1,null],[11.1,48.1],[11.0,48.0]]]]"));
        bauvorhaben(database, ordinateText, umgriff("[[[[11.0,48.0],[\"11.1\",48.0],[11.1,48.1],[11.0,48.0]]]]"));
        bauvorhaben(database, ringNull, umgriff("[[null]]"));
        bauvorhaben(database, valid, ONLY_UMGRIFF);

        final var exception = assertThrows(FlywayException.class, () -> migrate(database));

        assertThat(exception.getMessage(), containsString("ungültigen Koordinaten"));
        assertThat(exception.getMessage(), containsString(emptyPosition));
        assertThat(exception.getMessage(), containsString(oneOrdinate));
        assertThat(exception.getMessage(), containsString(ordinateNull));
        assertThat(exception.getMessage(), containsString(ordinateText));
        assertThat(exception.getMessage(), containsString(ringNull));
        assertThat(exception.getMessage(), not(containsString(valid)));
    }

    /**
     * Kommt ein Flurstück in einer Verortung mehrfach mit verschiedenen Polygonen vor, bricht V52 mit Eigentümer und
     * Flurstück ab. Gleiche Polygone, auch mit anderem Startpunkt des Rings, werden weiterhin zusammengefasst.
     */
    @Test
    void flurstueckWithDifferentPolygonsAbortsWithAffectedIds() {
        final var database = databaseUpToV50("verortungmigrationflurstueck");
        final var different = UUID.randomUUID().toString();
        final var same = UUID.randomUUID().toString();
        final var flurstuecke = """
        {"multiPolygon":%s,"gemarkungen":[{"nummer":1900,"flurstuecke":[
          {"nummer":"7","zaehler":7,"multiPolygon":%s},
          {"nummer":"7","zaehler":7,"gemarkungNummer":1900,"multiPolygon":%s}]}]}""";
        final var shifted = """
        {"type":"MultiPolygon","coordinates":[[[[11.1,48.0],[11.1,48.1],[11.0,48.1],[11.0,48.0],[11.1,48.0]]]]}""";
        final var other = """
        {"type":"MultiPolygon","coordinates":[[[[12.0,48.0],[12.1,48.0],[12.1,48.1],[12.0,48.0]]]]}""";
        bauvorhaben(database, different, flurstuecke.formatted(SQUARE, SQUARE, other));
        bauvorhaben(database, same, flurstuecke.formatted(SQUARE, SQUARE, shifted));

        final var exception = assertThrows(FlywayException.class, () -> migrate(database));

        assertThat(exception.getMessage(), containsString("verschiedenen Polygonen"));
        assertThat(exception.getMessage(), containsString(different + " (Gemarkung 1900, Flurstück 7)"));
        assertThat(exception.getMessage(), not(containsString(same)));
    }

    /**
     * Legt eine Datenbank im Container der Spring-Tests an. Testcontainers verwendet einen Container nur bei exakt
     * gleicher URL wieder, deshalb kommt sie aus der Konfiguration der Spring-Tests.
     */
    private static DataSource createDatabase(final String name) {
        final var yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application-unittest.yml"));
        final var sharedUrl = Objects.requireNonNull(yaml.getObject()).getProperty("spring.datasource.url");
        final var shared = new JdbcTemplate(new SimpleDriverDataSource(new ContainerDatabaseDriver(), sharedUrl));
        shared.execute("CREATE DATABASE " + name);

        final var containerUrl = shared.execute(
            (ConnectionCallback<String>) connection -> connection.getMetaData().getURL()
        );
        final var server = containerUrl.replaceFirst("/[^/?]+(\\?.*)?$", "/");
        final var dataSource = new DriverManagerDataSource(
            server + name + "?currentSchema=isidbuser,public",
            CONTAINER_USER,
            CONTAINER_PASSWORD
        );
        // Die Rolle isidbuser gilt für den ganzen Container und existiert bereits durch init-isidbuser.sql.
        new JdbcTemplate(dataSource).execute("CREATE SCHEMA isidbuser AUTHORIZATION isidbuser");
        return dataSource;
    }

    private static JdbcTemplate databaseUpToV50(final String name) {
        final var dataSource = createDatabase(name);
        Flyway.configure()
            .dataSource(dataSource)
            .schemas("isidbuser")
            .locations("classpath:db/migration")
            .target("51")
            .load()
            .migrate();
        return new JdbcTemplate(dataSource);
    }

    private static void migrate(final JdbcTemplate database) {
        Flyway.configure()
            .dataSource(database.getDataSource())
            .schemas("isidbuser")
            .locations("classpath:db/migration")
            .load()
            .migrate();
    }

    private static void bauvorhaben(final JdbcTemplate database, final String id, final String verortung) {
        database.update(
            """
            INSERT INTO isidbuser.bauvorhaben (id, name_vorhaben, sobon_relevant, verfahrensstand, verortung)
            VALUES (?, 'Bauvorhaben', 'FALSE', 'VORABFRAGE_OHNE_KONKRETEN_STAND', ?::jsonb)""",
            id,
            verortung
        );
    }

    private static String umgriff(final String coordinates) {
        return """
        {"multiPolygon":{"type":"MultiPolygon","coordinates":%s}}""".formatted(coordinates);
    }
}
