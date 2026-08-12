package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonStructuredProperty;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonStructuredPropertyDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class ZoonStructuredPropertyMapper implements InputObj2DomainObjMapper<ZoonStructuredPropertyDTO, ZoonStructuredProperty> {

    private final ZoonPropertyMapper zoonPropertyMapper;

    public ZoonStructuredPropertyMapper(ZoonPropertyMapper zoonPropertyMapper) {
        this.zoonPropertyMapper = zoonPropertyMapper;
    }

    @Override
    public ZoonStructuredProperty inputRequestObj2DomainObj(ZoonStructuredPropertyDTO inputRequest) {

        ZoonStructuredProperty zoonStructuredProperty = new ZoonStructuredProperty();
        zoonStructuredProperty.setId(stringToObjectId(inputRequest.getId()));
        zoonStructuredProperty.setName(inputRequest.getName());
        zoonStructuredProperty.setLabel(new Multilingual(inputRequest.getLabelIT(), inputRequest.getLabelEN()));
        zoonStructuredProperty.setPlaceholder(new Multilingual(inputRequest.getPlaceholderIT(), inputRequest.getPlaceholderEN()));
        zoonStructuredProperty.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        zoonStructuredProperty.setEntityDisplayName(inputRequest.getEntityDisplayName());
        zoonStructuredProperty.setAddRowListener(inputRequest.getAddRowListener());
        zoonStructuredProperty.setRemoveRowListener(inputRequest.getRemoveRowListener());

        if (inputRequest.getProperties() != null) {
            zoonStructuredProperty.setProperties(inputRequest.getProperties().stream().map(zoonPropertyMapper::inputRequestObj2DomainObj).toList());
        }
        else {
            zoonStructuredProperty.setProperties(new java.util.ArrayList<>());
        }

        return zoonStructuredProperty;
    }

    @Override
    public ZoonStructuredPropertyDTO domainObj2InputRequestObj(ZoonStructuredProperty domainObject) {

        ZoonStructuredPropertyDTO dto = new ZoonStructuredPropertyDTO();
        dto.setId(objectIdToString(domainObject.getId()));
        dto.setName(domainObject.getName());
        dto.setLabelIT(domainObject.getLabel().getIt());
        dto.setLabelEN(domainObject.getLabel().getEn());
        dto.setPlaceholderIT(domainObject.getPlaceholder().getIt());
        dto.setPlaceholderEN(domainObject.getPlaceholder().getEn());
        dto.setEntityId(objectIdToString(domainObject.getEntityId()));
        dto.setEntityDisplayName(domainObject.getEntityDisplayName());
        dto.setAddRowListener(domainObject.getAddRowListener());
        dto.setRemoveRowListener(domainObject.getRemoveRowListener());
        if (domainObject.getProperties() != null) {
            dto.setProperties(domainObject.getProperties().stream().map(zoonPropertyMapper::domainObj2InputRequestObj).toList());
        }
        else {
            dto.setProperties(new java.util.ArrayList<>());
        }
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
