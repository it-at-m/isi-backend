package de.muenchen.isi.api.validation;

import de.muenchen.isi.api.dto.infrastruktureinrichtung.GrundschuleDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.GsNachmittagBetreuungDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.HausFuerKinderDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.HortDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.InfrastruktureinrichtungDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.KindergartenDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.KinderkrippeDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.MittelschuleDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.TagesheimDto;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Einrichtungstraeger;
import de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusInfrastruktureinrichtung;
import de.muenchen.isi.infrastructure.entity.infrastruktureinrichtung.Tagesheim;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Component;

@Component
@NoArgsConstructor
public class EinrichtungstraegerValidator
    implements ConstraintValidator<EinrichtungstraegerValid, InfrastruktureinrichtungDto>
{

    /**
     * Prüft, ob das Feld einrichtungstraeger nicht null ist.
     * null ist jedoch erlaubt, wenn {@link InfrastruktureinrichtungDto#getStatus()} nicht {@link StatusInfrastruktureinrichtung#BESTAND} ist.
     *
     * @param value   {@link InfrastruktureinrichtungDto} zum Validieren.
     * @param context in welchem die Validierung stattfindet.
     * @return true, falls der Einrichtungsträger einen gültigen Wert hat, andernfalls false.
     */
    @Override
    public boolean isValid(final InfrastruktureinrichtungDto value, final ConstraintValidatorContext context) {
        return value != null && einrichtungstraegerValid(value);
    }

    private boolean einrichtungstraegerValid(final InfrastruktureinrichtungDto value) {
        if (value instanceof KinderkrippeDto dtoKk) {
            var einrichtungstraeger = dtoKk.getEinrichtungstraeger();
            return this.isValidEinrichtungstraegerKinderkrippeKindergartenHausFuerKinderHort(einrichtungstraeger);
        }
        if (value instanceof KindergartenDto dtoKg) {
            var einrichtungstraeger = dtoKg.getEinrichtungstraeger();
            return this.isValidEinrichtungstraegerKinderkrippeKindergartenHausFuerKinderHort(einrichtungstraeger);
        }
        if (value instanceof HausFuerKinderDto dtoHk) {
            var einrichtungstraeger = dtoHk.getEinrichtungstraeger();
            return this.isValidEinrichtungstraegerKinderkrippeKindergartenHausFuerKinderHort(einrichtungstraeger);
        }
        if (value instanceof HortDto dtoHort) {
            var einrichtungstraeger = dtoHort.getEinrichtungstraeger();
            return this.isValidEinrichtungstraegerKinderkrippeKindergartenHausFuerKinderHort(einrichtungstraeger);
        }
        if (value instanceof TagesheimDto tagesheimDto) {
            var einrichtungstraeger = tagesheimDto.getEinrichtungstraeger();
            return einrichtungstraeger == Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG;
        }
        if (isStatusBestand(value)) {
            switch (value) {
                case GrundschuleDto dto3 -> {
                    var einrichtungstraeger = dto3.getSchule().getEinrichtungstraeger();
                    return this.isValidEinrichtungstraegerSchule(einrichtungstraeger);
                }
                case MittelschuleDto dto2 -> {
                    var einrichtungstraeger = dto2.getSchule().getEinrichtungstraeger();
                    return this.isValidEinrichtungstraegerSchule(einrichtungstraeger);
                }
                case GsNachmittagBetreuungDto dto1 -> {
                    var einrichtungstraeger = dto1.getEinrichtungstraeger();
                    return this.isValidEinrichtungstraeger(einrichtungstraeger);
                }
                default -> {
                    return true;
                }
            }
        } else {
            return true;
        }
    }

    /**
     * Überprüft, ob ein {@link InfrastruktureinrichtungDto} nicht den Status {@link StatusInfrastruktureinrichtung#BESTAND} hat.
     *
     * @param value Die zu überprüfende {@link InfrastruktureinrichtungDto}.
     * @return True, wenn der Status nicht {@link StatusInfrastruktureinrichtung#BESTAND} ist, ansonsten false.
     */
    public boolean isStatusBestand(final InfrastruktureinrichtungDto value) {
        return value.getStatus() == StatusInfrastruktureinrichtung.BESTAND;
    }

    /**
     * Überprüft, ob der {@link Einrichtungstraeger} der gegebenen Schule gültig ist.
     * Gültig bedeutet, dass der Einrichtungsträger in der Liste der Schulen enthalten ist.
     *
     * @param einrichtungstraeger Der zu überprüfende {@link Einrichtungstraeger}.
     * @return True, wenn der Einrichtungsträger gültig ist, ansonsten false.
     */
    public boolean isValidEinrichtungstraegerSchule(final Einrichtungstraeger einrichtungstraeger) {
        return (
            ObjectUtils.isNotEmpty(einrichtungstraeger) &&
            Einrichtungstraeger.getEinrichtungstraegerSchulen().contains(einrichtungstraeger)
        );
    }

    /**
     * Überprüft, ob der gegebene {@link Einrichtungstraeger} gültig ist.
     * Gültig bedeutet, dass der Einrichtungsträger in der Liste der Einrichtungsträger enthalten ist.
     *
     * @param einrichtungstraeger Der zu überprüfende {@link Einrichtungstraeger}.
     * @return True, wenn der Einrichtungsträger gültig ist, ansonsten false.
     */
    public boolean isValidEinrichtungstraeger(final Einrichtungstraeger einrichtungstraeger) {
        return (
            ObjectUtils.isNotEmpty(einrichtungstraeger) &&
            Einrichtungstraeger.getEinrichtungstraeger().contains(einrichtungstraeger)
        );
    }

    /**
     * Überprüft, ob der gegebene {@link Einrichtungstraeger} gültig ist.
     * Gültig bedeutet, dass der Einrichtungsträger in der Liste der Einrichtungsträger enthalten ist.
     *
     * @param einrichtungstraeger Der zu überprüfende {@link Einrichtungstraeger}.
     * @return True, wenn der Einrichtungsträger gültig ist, ansonsten false.
     */
    public boolean isValidEinrichtungstraegerKinderkrippeKindergartenHausFuerKinderHort(
        final Einrichtungstraeger einrichtungstraeger
    ) {
        return (
            einrichtungstraeger == null ||
            Einrichtungstraeger.getEinrichtungstraegerKinderkrippeKindergartenHausFuerKinderHort().contains(
                einrichtungstraeger
            )
        );
    }
}
