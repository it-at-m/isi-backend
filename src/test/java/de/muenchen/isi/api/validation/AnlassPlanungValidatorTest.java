package de.muenchen.isi.api.validation;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import de.muenchen.isi.api.dto.infrastruktureinrichtung.KinderkrippeDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.TagesheimDto;
import de.muenchen.isi.infrastructure.entity.enums.lookup.AnlassPlanung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp;
import org.junit.jupiter.api.Test;

public class AnlassPlanungValidatorTest {

    private final AnlassPlanungValidator validator = new AnlassPlanungValidator();

    @Test
    void isValidKinderkrippe() {
        final KinderkrippeDto value = new KinderkrippeDto();

        assertThat(this.validator.isValid(null, null), is(false));
        assertThat(this.validator.isValid(value, null), is(false));

        value.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.NEUBAU_BAU_GB);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.BAUPROGRAMM);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.REDUZIERUNG_PLAETZE_BEI_BESTANDSEINRICHTUNG);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.ERWEITERUNG_BESTEHENDER_EINRICHTUNG);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        assertThat(this.validator.isValid(value, null), is(true));
    }

    @Test
    void isValidTagesheim() {
        final TagesheimDto value = new TagesheimDto();

        assertThat(this.validator.isValid(null, null), is(false));
        assertThat(this.validator.isValid(value, null), is(false));

        value.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);
        assertThat(this.validator.isValid(value, null), is(false));

        value.setAnlassPlanung(AnlassPlanung.NEUBAU_BAU_GB);
        assertThat(this.validator.isValid(value, null), is(false));

        value.setAnlassPlanung(AnlassPlanung.BAUPROGRAMM);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.REDUZIERUNG_PLAETZE_BEI_BESTANDSEINRICHTUNG);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.ERWEITERUNG_BESTEHENDER_EINRICHTUNG);
        assertThat(this.validator.isValid(value, null), is(true));

        value.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        assertThat(this.validator.isValid(value, null), is(true));
    }
}
