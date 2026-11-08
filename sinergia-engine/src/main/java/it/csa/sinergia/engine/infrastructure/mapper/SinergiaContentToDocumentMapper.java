package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaContentDocument;
import org.springframework.stereotype.Component;

@Component
public class SinergiaContentToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaContent, SinergiaContentDocument> {
    @Override
    public SinergiaContentDocument domainObj2OutputObject(SinergiaContent domain) {
        SinergiaContentDocument document = new SinergiaContentDocument();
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
        document.setLayoutName(domain.getLayoutName());

        return document;
    }

    @Override
    public SinergiaContent outputObj2DomainObj(SinergiaContentDocument entity) {
        SinergiaContent zoonContent = new SinergiaContent();
        zoonContent.setId(entity.getId());
        zoonContent.setContent(new Reference(entity.getContentId(), entity.getContentName(), entity.getLabelIT(), entity.getLabelEN(), null));
        zoonContent.setEntity(new Reference(entity.getEntityId(), entity.getEntityName(), null, null, null));
        zoonContent.setLabel(new Multilingual(entity.getLabelIT(), entity.getLabelEN()));
        zoonContent.setPlaceholder(new Multilingual(entity.getPlaceholderIT(), entity.getPlaceholderEN()));
        zoonContent.setMultiple(entity.getMultiple());
        zoonContent.setByReference(entity.getByReference());
        zoonContent.setLayoutName(entity.getLayoutName());

        return zoonContent;
    }
}
