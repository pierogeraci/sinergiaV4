package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaStructuredPropertyDocument;
import org.springframework.stereotype.Component;

@Component
public class SinergiaStructuredPropertyDocumentMapper implements DomainObj2OutputObjMapper<SinergiaStructuredProperty, SinergiaStructuredPropertyDocument> {

    private final SinergiaPropertyDocumentMapper zoonPropertyDocumentMapper;

    public SinergiaStructuredPropertyDocumentMapper(SinergiaPropertyDocumentMapper zoonPropertyDocumentMapper) {
        this.zoonPropertyDocumentMapper = zoonPropertyDocumentMapper;
    }

    @Override
    public SinergiaStructuredPropertyDocument domainObj2OutputObject(SinergiaStructuredProperty domain) {

        SinergiaStructuredPropertyDocument document = new SinergiaStructuredPropertyDocument();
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
    public SinergiaStructuredProperty outputObj2DomainObj(SinergiaStructuredPropertyDocument document) {

        SinergiaStructuredProperty zoonStructuredProperty = new SinergiaStructuredProperty();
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
