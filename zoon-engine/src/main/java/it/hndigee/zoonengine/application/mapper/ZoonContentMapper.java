package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonContent;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonContentDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonContentMapper implements InputObj2DomainObjMapper<ZoonContentDTO, ZoonContent> {

    @Autowired
    private ReferenceMapper referenceMapper;

    @Override
    public ZoonContent inputRequestObj2DomainObj(ZoonContentDTO inputRequest) {
        ZoonContent zoonContent = new ZoonContent();
        zoonContent.setId(stringToObjectId(inputRequest.getId()));
        if (inputRequest.getContent() != null) {
            zoonContent.setContent(referenceMapper.inputRequestObj2DomainObj(inputRequest.getContent()));
        }
        else {
            zoonContent.setContent(null);
        }
        if (inputRequest.getEntity() != null) {
            zoonContent.setEntity(referenceMapper.inputRequestObj2DomainObj(inputRequest.getEntity()));
        }
        else {
            zoonContent.setEntity(null);
        }
        zoonContent.setLabel(new Multilingual(inputRequest.getLabelIT(), inputRequest.getLabelEN()));
        zoonContent.setPlaceholder(new Multilingual(inputRequest.getPlaceholderIT(), inputRequest.getPlaceholderEN()));
        zoonContent.setMultiple(inputRequest.getMultiple());
        zoonContent.setByReference(inputRequest.getByReference());

        return zoonContent;
    }

    @Override
    public ZoonContentDTO domainObj2InputRequestObj(ZoonContent domainObject) {
        ZoonContentDTO dto = new ZoonContentDTO();
        dto.setId(objectIdToString(domainObject.getId()));
        if (domainObject.getContent() != null) {
            dto.setContent(referenceMapper.domainObj2InputRequestObj(domainObject.getContent()));
        }
        else {
            dto.setContent(null);
        }
        if (domainObject.getEntity() != null) {
            dto.setEntity(referenceMapper.domainObj2InputRequestObj(domainObject.getEntity()));
        }
        else {
            dto.setEntity(null);
        }
        dto.setLabelIT(domainObject.getLabel().getIt());
        dto.setLabelEN(domainObject.getLabel().getEn());
        dto.setPlaceholderIT(domainObject.getPlaceholder().getIt());
        dto.setPlaceholderEN(domainObject.getPlaceholder().getEn());
        dto.setMultiple(domainObject.getMultiple());
        dto.setByReference(domainObject.getByReference());
        dto.setCreationUser(domainObject.getCreationUser());
        dto.setCreationDate(domainObject.getCreationDate());
        dto.setModificationUser(domainObject.getModificationUser());
        dto.setModificationDate(domainObject.getModificationDate());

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
