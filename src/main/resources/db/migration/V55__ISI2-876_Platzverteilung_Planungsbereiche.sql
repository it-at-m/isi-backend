-- ISI2-876: Abweichende Verteilung der Plätze einer Einrichtung auf Kitaplanungsbereiche bzw. Grundschulsprengel.
-- Jede Spalte enthält eine Liste [{"planungsbereich": "...", "anteil": 60}, ...]. Eine leere Liste bedeutet:
-- alle Plätze gehören zum Planungsbereich der Verortung. Pentaho überträgt die Spalten unverändert ins Reporting.
BEGIN;

ALTER TABLE isidbuser.kinderkrippe
    ADD COLUMN verteilung_kitaplanungsbereiche jsonb DEFAULT '[]'::jsonb;

ALTER TABLE isidbuser.kindergarten
    ADD COLUMN verteilung_kitaplanungsbereiche jsonb DEFAULT '[]'::jsonb;

-- Haus für Kinder: Kita-Plätze (Krippe und Kindergarten) und Hortplätze werden getrennt verteilt.
ALTER TABLE isidbuser.haus_fuer_kinder
    ADD COLUMN verteilung_kitaplanungsbereiche jsonb DEFAULT '[]'::jsonb,
    ADD COLUMN verteilung_grundschulsprengel   jsonb DEFAULT '[]'::jsonb;

ALTER TABLE isidbuser.gs_nachmittag_betreuung
    ADD COLUMN verteilung_grundschulsprengel jsonb DEFAULT '[]'::jsonb;

COMMIT;
