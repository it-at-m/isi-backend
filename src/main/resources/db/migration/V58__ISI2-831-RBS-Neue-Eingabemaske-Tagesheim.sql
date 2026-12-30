BEGIN;

--
-- Tagesheim
--
CREATE TABLE IF NOT EXISTS isidbuser.tagesheim (
    id                                     character varying(36) NOT NULL,
    fertigstellungsmonat                   integer,
    einrichtungstraeger                    character varying(255) NOT NULL DEFAULT 'STAEDTISCHE_EINRICHTUNG',
    integrationseinrichtung                boolean,
    link_ke_plus                           varchar(8000),
    gesamtplaetze_nach_be                  integer,
    tagesheimplaetze_nach_be               integer,
    belegung_tagesheimplaetze              integer,
    ueberregionale_tagesheimplaetze        integer,
    soll_belegung_tagesheimplaetze_ke_plus integer,
    soll_belegung_tagesheimplaetze         integer,
    integrationsplaetze_tagesheim_ke_plus  integer,
    integrationsplaetze_tagesheim          integer,
    belegung_integrationsplaetze_tagesheim integer,

    CONSTRAINT tagesheim_pkey
    PRIMARY KEY (id),

    CONSTRAINT fk_id_infrastruktureinrichtung_id
    FOREIGN KEY (id)
    REFERENCES isidbuser.infrastruktureinrichtung (id),

    CONSTRAINT tagesheim_einrichtungstraeger_check
    CHECK (
              einrichtungstraeger IN (
                  'STAEDTISCHE_EINRICHTUNG'
              )
          )
    );

--
-- Bedarfsmeldungen für Tagesheim ermöglichen.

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
              'HORT',
              'TAGESHEIM'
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
              'HORT',
              'TAGESHEIM'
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
              'HORT',
              'TAGESHEIM'
        ));

---
--- Persönlichen Filter um neue Infrastruktureinrichtung Tagesheim erweitern
---

-- Add selectTagesheim flag into persoenliche_filter JSON for filters migrated by V43
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname='isidbuser' AND tablename='benutzer') THEN
UPDATE isidbuser.benutzer b
SET persoenliche_filter = COALESCE(
        (
            SELECT jsonb_agg(
                           CASE
                               WHEN (elem->'filterSettings') ? 'selectTagesheim' THEN elem
                               ELSE jsonb_set(elem, '{filterSettings,selectTagesheim}', 'false'::jsonb, true)
                               END
                   )
            FROM jsonb_array_elements(b.persoenliche_filter) AS t(elem)
        ),
        '[]'::jsonb
                          )
WHERE b.persoenliche_filter IS NOT NULL;
END IF;
END$$;

ALTER TABLE isidbuser.tagesheim
    OWNER TO isidbuser;

COMMIT;