package de.muenchen.isi.api.validation;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import de.muenchen.isi.api.dto.common.PlatzverteilungEintragDto;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlatzverteilungValidatorTest {

    private final PlatzverteilungValidator validator = new PlatzverteilungValidator();

    @Test
    void isValidOhneVerteilung() {
        assertThat(validator.isValid(null, null), is(true));
        assertThat(validator.isValid(List.of(), null), is(true));
    }

    @Test
    void isValidSummeHundert() {
        assertThat(validator.isValid(List.of(eintrag("21_45", 60), eintrag("22_15", 40)), null), is(true));
        assertThat(validator.isValid(List.of(eintrag("21_45", 100)), null), is(true));
    }

    @Test
    void isInvalidSummeUngleichHundert() {
        assertThat(validator.isValid(List.of(eintrag("21_45", 60), eintrag("22_15", 30)), null), is(false));
        assertThat(validator.isValid(List.of(eintrag("21_45", 70), eintrag("22_15", 40)), null), is(false));
        assertThat(validator.isValid(List.of(eintrag("21_45", 60), eintrag("22_15", null)), null), is(false));
    }

    @Test
    void isInvalidDoppelterPlanungsbereich() {
        assertThat(validator.isValid(List.of(eintrag("21_45", 50), eintrag("21_45", 50)), null), is(false));
        assertThat(validator.isValid(List.of(eintrag("21_45", 50), eintrag(" 21_45 ", 50)), null), is(false));
    }

    @Test
    void isInvalidMitNullEintrag() {
        final var verteilung = new ArrayList<PlatzverteilungEintragDto>();
        verteilung.add(eintrag("21_45", 100));
        verteilung.add(null);
        assertThat(validator.isValid(verteilung, null), is(false));
    }

    private static PlatzverteilungEintragDto eintrag(final String planungsbereich, final Integer anteil) {
        final var eintrag = new PlatzverteilungEintragDto();
        eintrag.setPlanungsbereich(planungsbereich);
        eintrag.setAnteil(anteil);
        return eintrag;
    }
}
