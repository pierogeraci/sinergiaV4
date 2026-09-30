package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonStructuredProperty;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonStructuredPropertyDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonStructuredPropertyDocumentMapper implements DomainObj2OutputObjMapper<ZoonStructuredProperty, ZoonStructuredPropertyDocument> {

    private final ZoonPropertyDocumentMapper zoonPropertyDocumentMapper;

    public ZoonStructuredPropertyDocumentMapper(ZoonPropertyDocumentMapper zoonPropertyDocumentMapper) {
        this.zoonPropertyDocumentMapper = zoonPropertyDocumentMapper;
    }

    @Override
    public ZoonStructuredPropertyDocument domainObj2OutputObject(ZoonStructuredProperty domain) {

        ZoonStructuredPropertyDocument document = new ZoonStructuredPropertyDocument();
        document.setId(domain.getId());
        document.setName(domain.getName());
        document.setLabelIT(domain.getLabel().getIt());
        document.setLabelEN(domain.getLabel().getEn());
        document.setPlaceholderIT(domain.getPlaceholder().getIt());
        document.setPlaceholderEN(domain.getPlaceholder().getEn());
        document.setEntityId(domain.getEntityId());
        document.setEntityDisplayName(domain.getEntityDisplayName());
        document.setAddRowListener(domain.getAddRowListener());
        document.setRemoveRowListener(domain.getRemoveRowListener());
        if (domain.getProperties() != null) {
            document.setProperties(domain.getProperties().stream().map(zoonPropertyDocumentMapper::domainObj2OutputObject).toList());
        }
        else {
            document.setProperties(new java.util.ArrayList<>());
        }
        return document;
    }

    @Override
    public ZoonStructuredProperty outputObj2DomainObj(ZoonStructuredPropertyDocument document) {

        ZoonStructuredProperty zoonStructuredProperty = new ZoonStructuredProperty();
        zoonStructuredProperty.setId(document.getId());
        zoonStructuredProperty.setName(document.getName());
        zoonStructuredProperty.setLabel(new Multilingual(document.getLabelIT(), document.getLabelEN()));
        zoonStructuredProperty.setPlaceholder(new Multilingual(document.getPlaceholderIT(), document.getPlaceholderEN()));
        zoonStructuredProperty.setEntityId(document.getEntityId());
        zoonStructuredProperty.setEntityDisplayName(document.getEntityDisplayName());
        zoonStructuredProperty.setAddRowListener(document.getAddRowListener());
        zoonStructuredProperty.setRemoveRowListener(document.getRemoveRowListener());
        if (document.getProperties() != null) {
            zoonStructuredProperty.setProperties(document.getProperties().stream()
                    .map(zoonPropertyDocumentMapper::outputObj2DomainObj)
                    .toList());
        }
        else {
            zoonStructuredProperty.setProperties(new java.util.ArrayList<>());
        }
        return zoonStructuredProperty;
    }
}
