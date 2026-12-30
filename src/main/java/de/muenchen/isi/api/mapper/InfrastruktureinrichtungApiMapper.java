/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2022
 */
package de.muenchen.isi.api.mapper;

import de.muenchen.isi.api.dto.infrastruktureinrichtung.GrundschuleDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.GsNachmittagBetreuungDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.HausFuerKinderDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.HortDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.InfrastruktureinrichtungDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.KindergartenDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.KinderkrippeDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.MittelschuleDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.NachbarschaftstreffDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.TagesheimDto;
import de.muenchen.isi.configuration.MapstructConfiguration;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.GrundschuleModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.GsNachmittagBetreuungModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.HausFuerKinderModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.HortModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.InfrastruktureinrichtungModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.KindergartenModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.KinderkrippeModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.MittelschuleModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.NachbarschaftstreffModel;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.TagesheimModel;
import org.mapstruct.Mapper;
import org.mapstruct.SubclassMapping;

@Mapper(config = MapstructConfiguration.class)
public interface InfrastruktureinrichtungApiMapper {
    @SubclassMapping(source = GrundschuleDto.class, target = GrundschuleModel.class)
    @SubclassMapping(source = GsNachmittagBetreuungDto.class, target = GsNachmittagBetreuungModel.class)
    @SubclassMapping(source = HausFuerKinderDto.class, target = HausFuerKinderModel.class)
    @SubclassMapping(source = KindergartenDto.class, target = KindergartenModel.class)
    @SubclassMapping(source = KinderkrippeDto.class, target = KinderkrippeModel.class)
    @SubclassMapping(source = MittelschuleDto.class, target = MittelschuleModel.class)
    @SubclassMapping(source = NachbarschaftstreffDto.class, target = NachbarschaftstreffModel.class)
    @SubclassMapping(source = HortDto.class, target = HortModel.class)
    @SubclassMapping(source = TagesheimDto.class, target = TagesheimModel.class)
    InfrastruktureinrichtungModel dto2Model(final InfrastruktureinrichtungDto dto);

    @SubclassMapping(source = GrundschuleModel.class, target = GrundschuleDto.class)
    @SubclassMapping(source = GsNachmittagBetreuungModel.class, target = GsNachmittagBetreuungDto.class)
    @SubclassMapping(source = HausFuerKinderModel.class, target = HausFuerKinderDto.class)
    @SubclassMapping(source = KindergartenModel.class, target = KindergartenDto.class)
    @SubclassMapping(source = KinderkrippeModel.class, target = KinderkrippeDto.class)
    @SubclassMapping(source = MittelschuleModel.class, target = MittelschuleDto.class)
    @SubclassMapping(source = NachbarschaftstreffModel.class, target = NachbarschaftstreffDto.class)
    @SubclassMapping(source = HortModel.class, target = HortDto.class)
    @SubclassMapping(source = TagesheimModel.class, target = TagesheimDto.class)
    InfrastruktureinrichtungDto model2Dto(final InfrastruktureinrichtungModel model);
}
