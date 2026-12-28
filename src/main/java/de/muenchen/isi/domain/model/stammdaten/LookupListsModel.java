package de.muenchen.isi.domain.model.stammdaten;

import lombok.Data;

@Data
public class LookupListsModel {

    private LookupListModel uncertainBoolean;

    private LookupListModel artDokument;

    private LookupListModel artAbfrage;

    private LookupListModel sobonVerfahrensgrundsaetzeJahr;

    private LookupListModel verfahrensstandBauleitplanverfahren;

    private LookupListModel verfahrensstandBaugenehmigungsverfahren;

    private LookupListModel verfahrensstandWeiteresVerfahren;

    private LookupListModel verfahrensstand;

    private LookupListModel statusAbfrage;

    private LookupListModel wesentlicheRechtsgrundlageBaugenehmigungsverfahren;

    private LookupListModel wesentlicheRechtsgrundlageWeiteresVerfahren;

    private LookupListModel wesentlicheRechtsgrundlageBauvorhaben;

    private LookupListModel wesentlicheRechtsgrundlage;

    private LookupListModel planart;

    private LookupListModel artBaulicheNutzung;

    private LookupListModel artBaulicheNutzungBauvorhaben;

    private LookupListModel statusInfrastruktureinrichtung;

    private LookupListModel anlassPlanung;

    private LookupListModel anlassPlanungTagesheim;

    private LookupListModel einrichtungstraeger;

    private LookupListModel einrichtungstraegerSchulen;

    private LookupListModel einrichtungstraegerKinderkrippeKindergartenHausFuerKinderHort;

    private LookupListModel infrastruktureinrichtungTyp;

    private LookupListModel artGsNachmittagBetreuung;

    private LookupListModel sobonOrientierungswertJahr;

    private LookupListModel sobonOrientierungswertJahrWithoutStandortabfrage;

    private LookupListModel bauratenmethodik;

    private LookupListModel kooperation;

    private LookupListModel infrastruktureinrichtungArt;
}
