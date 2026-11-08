package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ReferenceDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class ReferenceMapper implements InputObj2DomainObjMapper<ReferenceDTO, Reference> {
    @Override
    public Reference inputRequestObj2DomainObj(ReferenceDTO inputRequest) {
        if (inputRequest == null) {
            return null;
        }
        Reference reference = new Reference();
        reference.setId(stringToObjectId(inputRequest.getId()));
        reference.setName(inputRequest.getName());
        reference.setLabelIT(inputRequest.getLabelIT());
        reference.setLabelEN(inputRequest.getLabelEN());
        // Default includeDescendants to false if not provided to avoid unintended propagation
        reference.setIncludeDescendants(inputRequest.getIncludeDescendants() != null ? inputRequest.getIncludeDescendants() : Boolean.FALSE);
        return reference;
    }

    @Override
    public ReferenceDTO domainObj2InputRequestObj(Reference domainObject) {
        if (domainObject == null) {
            return null;
        }
        ReferenceDTO dto = new ReferenceDTO();
        dto.setId(objectIdToString(domainObject.getId()));
        dto.setName(domainObject.getName());
        dto.setLabelIT(domainObject.getLabelIT());
        dto.setLabelEN(domainObject.getLabelEN());
        dto.setIncludeDescendants(domainObject.getIncludeDescendants());
        return dto;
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
