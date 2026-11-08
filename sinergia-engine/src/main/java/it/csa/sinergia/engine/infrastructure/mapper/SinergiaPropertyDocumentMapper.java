package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaPropertyDocument;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;

@Component
public class SinergiaPropertyDocumentMapper implements DomainObj2OutputObjMapper<SinergiaProperty, SinergiaPropertyDocument> {

    @Override
    public SinergiaPropertyDocument domainObj2OutputObject(SinergiaProperty domain) {

        SinergiaPropertyDocument document = new SinergiaPropertyDocument();
        document.setId(domain.getId());
        document.setPropertyName(domain.getPropertyName());
        document.setEntityId(domain.getEntityId());
        document.setStructuredId(domain.getStructuredId());
        document.setCreationDate(domain.getCreationDate());
        document.setModificationDate(domain.getModificationDate());
        document.setCreationUser(domain.getCreationUser());
        document.setModificationUser(domain.getModificationUser());
        if (domain.getEntityReferenceList() != null) {
            HashMap<ObjectId, Boolean> hashMap = new HashMap<>();
            for (Reference ref : domain.getEntityReferenceList()) {
                hashMap.put(ref.getId(), ref.getIncludeDescendants());
            }
            document.setEntityReferenceListIds(hashMap);
        } else {
            document.setEntityReferenceListIds(null);
        }
        document.setLabelIT(domain.getLabel().getIt());
        document.setLabelEN(domain.getLabel().getEn());
        if (domain.getPlaceholder() != null) {
            document.setPlaceholderIT(domain.getPlaceholder().getIt());
            document.setPlaceholderEN(domain.getPlaceholder().getEn());
        }
        else {
            document.setPlaceholderIT("");
            document.setPlaceholderEN("");
        }
        document.setType(domain.getType().name().toLowerCase());
        document.setWidget(domain.getWidget().name().toLowerCase());
        document.setOption(domain.getOption().name().toLowerCase());
        document.setStringValue(domain.getStringValue());
        document.setRuleValueId(domain.getRuleValueId());
        document.setRuleValueDisplayName(domain.getRuleValueDisplayName());
        document.setDatePattern(domain.getDatePattern());
        document.setMultipleLookup(domain.getMultipleLookup());
        document.setCreateAction(domain.getCreateAction());
        document.setIncludeDescendant(domain.getIncludeDescendant());
        document.setMultiple(domain.getMultiple());
        document.setFilters(domain.getFilters());
        document.setValidator(domain.getValidator());
        document.setListener(domain.getListener());
        document.setSortable(domain.isSortable());
        document.setSearchable(domain.isSearchable());
        document.setTableColumn(domain.isTableColumn());
        document.setLookupTableColumn(domain.isLookupTableColumn());

        return document;
    }

    @Override
    public SinergiaProperty outputObj2DomainObj(SinergiaPropertyDocument entity) {

        SinergiaProperty zoonProperty = new SinergiaProperty();
        zoonProperty.setId(entity.getId());
        zoonProperty.setPropertyName(entity.getPropertyName());
        zoonProperty.setEntityId(entity.getEntityId());
        zoonProperty.setStructuredId(entity.getStructuredId());
        zoonProperty.setCreationDate(entity.getCreationDate());
        zoonProperty.setModificationDate(entity.getModificationDate());
        zoonProperty.setCreationUser(entity.getCreationUser());
        zoonProperty.setModificationUser(entity.getModificationUser());
        if (entity.getEntityReferenceListIds() != null) {
            ArrayList<Reference> referenceList = new ArrayList<>();
            for (ObjectId key : entity.getEntityReferenceListIds().keySet()) {
                Reference reference = new Reference();
                reference.setId(key);
                reference.setIncludeDescendants(entity.getEntityReferenceListIds().get(key));
                referenceList.add(reference);
            }
            zoonProperty.setEntityReferenceList(referenceList);
        } else {
            zoonProperty.setEntityReferenceList(new ArrayList<>());
        }
        zoonProperty.setLabel(new Multilingual(entity.getLabelIT(), entity.getLabelEN()));
        zoonProperty.setPlaceholder(new Multilingual(entity.getPlaceholderIT(), entity.getPlaceholderEN()));
        zoonProperty.setType(SinergiaProperty.ZoonPropertyType.valueOf(entity.getType().toUpperCase()));
        zoonProperty.setWidget(SinergiaProperty.ZoonPropertyWidget.valueOf(entity.getWidget().toUpperCase()));
        zoonProperty.setOption(SinergiaProperty.ZoonPropertyOption.valueOf(entity.getOption().toUpperCase()));
        zoonProperty.setStringValue(entity.getStringValue());
        zoonProperty.setRuleValueId(entity.getRuleValueId());
        zoonProperty.setRuleValueDisplayName(entity.getRuleValueDisplayName());
        zoonProperty.setDatePattern(entity.getDatePattern());
        zoonProperty.setMultipleLookup(entity.getMultipleLookup());
        zoonProperty.setCreateAction(entity.getCreateAction());
        zoonProperty.setIncludeDescendant(entity.getIncludeDescendant());
        zoonProperty.setMultiple(entity.getMultiple());
        zoonProperty.setFilters(entity.getFilters());
        zoonProperty.setValidator(entity.getValidator());
        zoonProperty.setListener(entity.getListener());
        zoonProperty.setSortable(entity.isSortable());
        zoonProperty.setSearchable(entity.isSearchable());
        zoonProperty.setTableColumn(entity.isTableColumn());
        zoonProperty.setLookupTableColumn(entity.isLookupTableColumn());

        return zoonProperty;

    }
}
