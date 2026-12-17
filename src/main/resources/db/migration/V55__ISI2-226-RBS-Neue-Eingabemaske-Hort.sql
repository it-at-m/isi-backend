BEGIN;

--
-- Hort
--
CREATE TABLE IF NOT EXISTS isidbuser.hort (
    id                                  character varying(36) NOT NULL,
    fertigstellungsmonat                integer,
    sobon_relevant                      varchar(255) NOT NULL DEFAULT 'UNSPECIFIED',
    einrichtungstraeger                 varchar(255) NOT NULL DEFAULT 'UNSPECIFIED',
    muenchner_kitafoerderung            boolean NOT NULL DEFAULT false,
    integrationseinrichtung             boolean NOT NULL DEFAULT false,
    regionalhort                        boolean NOT NULL DEFAULT false,
    name_traeger                        varchar(255),
    link_ke_plus                        varchar(8000),
    gesamtplaetze_nach_be               integer,
    hortplaetze_nach_be                 integer,
    belegung_hortplaetze                integer,
    ueberregionale_hortplaetze          integer,
    soll_belegung_hortplaetze_ke_plus   integer,
    soll_belegung_hortplaetze           integer,
    integrationsplaetze_hort_ke_plus    integer,
    integrationsplaetze_hort            integer,
    belegung_integrationsplaetze_hort   integer,

    CONSTRAINT hort_pkey
    PRIMARY KEY (id),

    CONSTRAINT fk_id_infrastruktureinrichtung_id
    FOREIGN KEY (id)
    REFERENCES isidbuser.infrastruktureinrichtung (id),

    CONSTRAINT hort_einrichtungstraeger_check
    CHECK (
              einrichtungstraeger IN (
                  'UNSPECIFIED',
                  'STAEDTISCHE_EINRICHTUNG',
                  'EINRICHTUNG_BETRIEBSTRAEGERSCHAFT',
                  'FREIE_GEMEINNUETZIGE_SONSTIGE',
                  'ELTERN_KIND_INITIATIVE'
              )
          )
    );

--
-- Bedarfsmeldungen für Hort ermöglichen.

ALTER TABLE isidbuser.bedarfsmeldung
DROP CONSTRAINT bedarfsmeldung_infrastruktureinrichtung_typ_check;

ALTER TABLE isidbuser.bedarfsmeldung
    ADD CONSTRAINT bedarfsmeldung_infrastruktureinrichtung_typ_check
        CHECK (infrastruktureinrichtung_typ IN (
              'UNSPECIFIED',
              'KINDERKRIPPE',
              'KINDERGARTEN',
              'GS_NACHMITTAG_BETREUUNG',
              'HAUS_FUER_KINDER',
              'GRUNDSCHULE',
              'MITTELSCHULE',
              'NACHBARSCHAFTSTREFF',
              'HORT'
             )
        );

ALTER TABLE isidbuser.sobon_orientierungswert_soziale_infrastruktur
    DROP CONSTRAINT sobon_orientierungswert_soziale_infrastru_einrichtungstyp_check;
ALTER TABLE isidbuser.sobon_orientierungswert_soziale_infrastruktur
    ADD CONSTRAINT sobon_orientierungswert_soziale_infrastru_einrichtungstyp_check
        CHECK (einrichtungstyp IN (
              'UNSPECIFIED',
              'KINDERKRIPPE',
              'KINDERGARTEN',
              'GS_NACHMITTAG_BETREUUNG',
              'HAUS_FUER_KINDER',
              'GRUNDSCHULE',
              'MITTELSCHULE',
              'NACHBARSCHAFTSTREFF',
              'HORT'
              )
        );

ALTER TABLE isidbuser.versorgungsquote_gruppenstaerke
DROP CONSTRAINT versorgungsquote_gruppenstae_infrastruktureinrichtung_typ_check;
ALTER TABLE isidbuser.versorgungsquote_gruppenstaerke
    ADD CONSTRAINT versorgungsquote_gruppenstae_infrastruktureinrichtung_typ_check
        CHECK (infrastruktureinrichtung_typ IN (
              'UNSPECIFIED',
              'KINDERKRIPPE',
              'KINDERGARTEN',
              'GS_NACHMITTAG_BETREUUNG',
              'HAUS_FUER_KINDER',
              'GRUNDSCHULE',
              'MITTELSCHULE',
              'NACHBARSCHAFTSTREFF',
              'HORT'
        ));

---
--- Persönlichen Filter um neue Infrastruktureinrichtung Hort erweitern
---

-- Add selectHort flag into persoenliche_filter JSON for filters migrated by V43
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname='isidbuser' AND tablename='benutzer') THEN
UPDATE isidbuser.benutzer b
SET persoenliche_filter = COALESCE(
        (
            SELECT jsonb_agg(
                           CASE
                               WHEN (elem->'filterSettings') ? 'selectHort' THEN elem
                               ELSE jsonb_set(elem, '{filterSettings,selectHort}', 'false'::jsonb, true)
                               END
                   )
            FROM jsonb_array_elements(b.persoenliche_filter) AS t(elem)
        ),
        '[]'::jsonb
                          )
WHERE b.persoenliche_filter IS NOT NULL;
END IF;
END$$;

ALTER TABLE isidbuser.hort
    OWNER TO isidbuser;

COMMIT;
