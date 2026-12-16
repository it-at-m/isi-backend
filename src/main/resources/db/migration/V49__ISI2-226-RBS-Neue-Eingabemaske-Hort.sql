BEGIN;

--
-- Hort
--
CREATE TABLE isidbuser.hort (
    id                                  character varying(36) NOT NULL,
    fertigstellungsmonat                integer,
    sobon_relevant                      varchar(255) NOT NULL DEFAULT 'UNSPECIFIED',
    einrichtungstraeger                 varchar(255) NOT NULL DEFAULT 'UNSPECIFIED',
    muenchner_kitafoerderung            boolean,
    integrationseinrichtung             boolean,
    regionalhort                        boolean,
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

ALTER TABLE isidbuser.hort
    OWNER TO isidbuser;

COMMIT;
