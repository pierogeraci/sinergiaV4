package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonPropertyRepresentation;
import it.hndigee.zoonengine.infrastructure.mapper.DomainObj2OutputObjMapper;
import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ZoonPropertyResponseDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class ZoonPropertyRepresentationMapper implements DomainObj2OutputObjMapper<ZoonPropertyResponseDTO, ZoonPropertyRepresentation> {

    @Override
    public ZoonPropertyRepresentation domainObj2OutputObject(ZoonPropertyResponseDTO domain) {
        ZoonPropertyRepresentation document = new ZoonPropertyRepresentation();
        document.setId(stringToObjectId(domain.getPropertyId()));
        document.setName(domain.getPropertyName());
        document.setEntityId(stringToObjectId(domain.getEntityId()));
        document.setEntityName(domain.getEntityName());
        document.setLabel(new Multilingual(domain.getLabelIT(), domain.getLabelEN()));
        return document;
    }

    @Override
    public ZoonPropertyResponseDTO outputObj2DomainObj(ZoonPropertyRepresentation entity) {
        ZoonPropertyResponseDTO responseDTO = new ZoonPropertyResponseDTO();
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
