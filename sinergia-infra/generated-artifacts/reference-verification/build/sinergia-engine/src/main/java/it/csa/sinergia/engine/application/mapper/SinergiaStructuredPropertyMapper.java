package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaStructuredPropertyDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class SinergiaStructuredPropertyMapper implements InputObj2DomainObjMapper<SinergiaStructuredPropertyDTO, SinergiaStructuredProperty> {

    private final SinergiaPropertyMapper zoonPropertyMapper;

    public SinergiaStructuredPropertyMapper(SinergiaPropertyMapper zoonPropertyMapper) {
        this.zoonPropertyMapper = zoonPropertyMapper;
    }

    @Override
    public SinergiaStructuredProperty inputRequestObj2DomainObj(SinergiaStructuredPropertyDTO inputRequest) {

        SinergiaStructuredProperty zoonStructuredProperty = new SinergiaStructuredProperty();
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
    public SinergiaStructuredPropertyDTO domainObj2InputRequestObj(SinergiaStructuredProperty domainObject) {

        SinergiaStructuredPropertyDTO dto = new SinergiaStructuredPropertyDTO();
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
