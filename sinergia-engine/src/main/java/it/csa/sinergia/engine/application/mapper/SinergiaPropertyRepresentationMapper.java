package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaPropertyRepresentation;
import it.csa.sinergia.engine.infrastructure.mapper.DomainObj2OutputObjMapper;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.SinergiaPropertyResponseDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class SinergiaPropertyRepresentationMapper implements DomainObj2OutputObjMapper<SinergiaPropertyResponseDTO, SinergiaPropertyRepresentation> {

    @Override
    public SinergiaPropertyRepresentation domainObj2OutputObject(SinergiaPropertyResponseDTO domain) {
        SinergiaPropertyRepresentation document = new SinergiaPropertyRepresentation();
        document.setId(stringToObjectId(domain.getPropertyId()));
        document.setName(domain.getPropertyName());
        document.setEntityId(stringToObjectId(domain.getEntityId()));
        document.setEntityName(domain.getEntityName());
        document.setLabel(new Multilingual(domain.getLabelIT(), domain.getLabelEN()));
        return document;
    }

    @Override
    public SinergiaPropertyResponseDTO outputObj2DomainObj(SinergiaPropertyRepresentation entity) {
        SinergiaPropertyResponseDTO responseDTO = new SinergiaPropertyResponseDTO();
        responseDTO.setPropertyId(objectIdToString(entity.getId()));
        responseDTO.setPropertyName(entity.getName());
        responseDTO.setEntityId(objectIdToString(entity.getEntityId()));
        responseDTO.setEntityName(entity.getEntityName());
        responseDTO.setLabelIT(entity.getLabel().getIt());
        responseDTO.setLabelEN(entity.getLabel().getEn());
        return responseDTO;
    }

    private String objectIdToString(ObjectId id) {
        if (id != null) {
            return id.toHexString();
        }
        return null;
    }

    private ObjectId stringToObjectId(String id) {
        if (id != null && !id.isEmpty()) {
            return new ObjectId(id);
        }
        return null;
    }
}
