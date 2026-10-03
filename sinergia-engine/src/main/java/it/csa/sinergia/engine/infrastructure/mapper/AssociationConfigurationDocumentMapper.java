package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.AssociationConfigurationDTO;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class AssociationConfigurationDocumentMapper implements DomainObj2OutputObjMapper<AssociationConfigurationDTO, AssociationConfigDocument> {

    @Override
    public AssociationConfigDocument domainObj2OutputObject(AssociationConfigurationDTO dto) {

        if (dto == null) {
            return null;
        }

        AssociationConfigDocument document = new AssociationConfigDocument();
        document.setId(dto.getId());
        document.setType(dto.getType());
        document.setValues(dto.getValues() != null ? new HashMap<>(dto.getValues()) : null);
        document.setPlaceholder(dto.isPlaceholder());
        document.setEntityType(dto.isEntityType());
        document.setMultipleLookup(dto.isMultipleLookup());
        document.setActionCreation(dto.isActionCreation());
        document.setMultiple(dto.isMultiple());
        document.setFilters(dto.isFilters());
        document.setPatterndate(dto.getPatterndate() != null ? new HashMap<>(dto.getPatterndate()) : null);
        return document;
    }

    @Override
    public AssociationConfigurationDTO outputObj2DomainObj(AssociationConfigDocument document) {

        if (document == null) {
            return null;
        }
        AssociationConfigurationDTO dto = new AssociationConfigurationDTO();
        dto.setId(document.getId());
        dto.setType(document.getType());
        dto.setValues(document.getValues() != null ? new HashMap<>(document.getValues()) : null);
        dto.setPlaceholder(document.isPlaceholder());
        dto.setEntityType(document.isEntityType());
        dto.setMultipleLookup(document.isMultipleLookup());
        dto.setActionCreation(document.isActionCreation());
        dto.setMultiple(document.isMultiple());
        dto.setFilters(document.isFilters());
        dto.setPatterndate(document.getPatterndate() != null ? new HashMap<>(document.getPatterndate()) : null);
        return dto;
    }
}
