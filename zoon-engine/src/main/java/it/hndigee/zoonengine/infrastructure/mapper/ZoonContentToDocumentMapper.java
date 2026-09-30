package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.Reference;
import it.hndigee.zoonengine.domain.model.ZoonContent;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonContentDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonContentToDocumentMapper implements DomainObj2OutputObjMapper<ZoonContent, ZoonContentDocument> {
    @Override
    public ZoonContentDocument domainObj2OutputObject(ZoonContent domain) {
        ZoonContentDocument document = new ZoonContentDocument();
        document.setId(domain.getId());
        document.setContentId(domain.getContent().getId());
        document.setContentName(domain.getContent().getName());
        document.setEntityId(domain.getEntity().getId());
        document.setEntityName(domain.getEntity().getName());
        document.setLabelIT(domain.getLabel().getIt());
        document.setLabelEN(domain.getLabel().getEn());
        document.setPlaceholderIT(domain.getPlaceholder().getIt());
        document.setPlaceholderEN(domain.getPlaceholder().getEn());
        document.setMultiple(domain.getMultiple());
        document.setByReference(domain.getByReference());

        return document;
    }

    @Override
    public ZoonContent outputObj2DomainObj(ZoonContentDocument entity) {
        ZoonContent zoonContent = new ZoonContent();
        zoonContent.setId(entity.getId());
        zoonContent.setContent(new Reference(entity.getContentId(), entity.getContentName(), entity.getLabelIT(), entity.getLabelEN(), null));
        zoonContent.setEntity(new Reference(entity.getEntityId(), entity.getEntityName(), null, null, null));
        zoonContent.setLabel(new Multilingual(entity.getLabelIT(), entity.getLabelEN()));
        zoonContent.setPlaceholder(new Multilingual(entity.getPlaceholderIT(), entity.getPlaceholderEN()));
        zoonContent.setMultiple(entity.getMultiple());
        zoonContent.setByReference(entity.getByReference());

        return zoonContent;
    }
}
