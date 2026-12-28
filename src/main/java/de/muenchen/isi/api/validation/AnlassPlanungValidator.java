package de.muenchen.isi.api.validation;

import de.muenchen.isi.api.dto.infrastruktureinrichtung.InfrastruktureinrichtungDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.KinderkrippeDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.TagesheimDto;
import de.muenchen.isi.infrastructure.entity.enums.lookup.AnlassPlanung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.EnumUtils;
import org.springframework.stereotype.Component;

@Component
@NoArgsConstructor
public class AnlassPlanungValidator implements ConstraintValidator<AnlassPlanungValid, InfrastruktureinrichtungDto> {

    /**
     * Überprüft, ob der gegebene {@link AnlassPlanung} gültig ist.
     *
     * @param value   {@link InfrastruktureinrichtungDto} zum Validieren.
     * @param context in welchem die Validierung stattfindet.
     * @return true, falls der Anlass der Planung einen gültigen Wert hat, andernfalls false.
     */
    @Override
    public boolean isValid(final InfrastruktureinrichtungDto value, final ConstraintValidatorContext context) {
        if (value == null || value.getAnlassPlanung() == null) {
            return false;
        }
        if (value instanceof TagesheimDto) {
            return AnlassPlanung.getAnlassPlanungTagesheim().contains(value.getAnlassPlanung());
        } else {
            return EnumUtils.getEnumList(AnlassPlanung.class).contains(value.getAnlassPlanung());
        }
    }
}
