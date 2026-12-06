package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaContentDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaContentMapper implements InputObj2DomainObjMapper<SinergiaContentDTO, SinergiaContent> {

    @Autowired
    private ReferenceMapper referenceMapper;

    @Override
    public SinergiaContent inputRequestObj2DomainObj(SinergiaContentDTO inputRequest) {
        SinergiaContent zoonContent = new SinergiaContent();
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
        zoonContent.setLayoutName(inputRequest.getLayoutName() == null || inputRequest.getLayoutName().isBlank()
                ? null : inputRequest.getLayoutName().trim());

        return zoonContent;
    }

    @Override
    public SinergiaContentDTO domainObj2InputRequestObj(SinergiaContent domainObject) {
        SinergiaContentDTO dto = new SinergiaContentDTO();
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
        dto.setLayoutName(domainObject.getLayoutName());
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
