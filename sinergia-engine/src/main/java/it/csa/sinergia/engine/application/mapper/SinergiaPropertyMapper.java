package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPropertyDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class SinergiaPropertyMapper implements InputObj2DomainObjMapper<SinergiaPropertyDTO, SinergiaProperty> {

    @Autowired
    private ReferenceMapper referenceMapper;

    @Override
    public SinergiaProperty inputRequestObj2DomainObj(SinergiaPropertyDTO inputRequest) {

        SinergiaProperty zoonProperty = new SinergiaProperty();
        zoonProperty.setId(stringToObjectId(inputRequest.getId()));
        zoonProperty.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        zoonProperty.setStructuredId(stringToObjectId(inputRequest.getStructuredId()));
        zoonProperty.setPropertyName(inputRequest.getPropertyName());
        zoonProperty.setLabel(new Multilingual(inputRequest.getLabelIT(), inputRequest.getLabelEN()));
        zoonProperty.setPlaceholder(new Multilingual(inputRequest.getPlaceholderIT(), inputRequest.getPlaceholderEN()));
        // FIX (Piero Geraci): widget/option/type null in input causavano NPE → 500 generico su
        // POST property e assign a structured property; ora errore applicativo 400 (@ControllerAdvice).
        if (inputRequest.getWidget() == null) {
            throw new IllegalArgumentException("PROPERTY_WIDGET_NULL");
        }
        if (inputRequest.getOption() == null) {
            throw new IllegalArgumentException("PROPERTY_OPTION_NULL");
        }
        if (inputRequest.getType() == null) {
            throw new IllegalArgumentException("PROPERTY_TYPE_NULL");
        }
        zoonProperty.setWidget(SinergiaProperty.ZoonPropertyWidget.valueOf(inputRequest.getWidget().toUpperCase()));
        zoonProperty.setOption(SinergiaProperty.ZoonPropertyOption.valueOf(inputRequest.getOption().toUpperCase()));
        zoonProperty.setStringValue(inputRequest.getStringValue());
        zoonProperty.setRuleValueId(stringToObjectId(inputRequest.getRuleValueId()));
        zoonProperty.setRuleValueDisplayName(inputRequest.getRuleValueDisplayName());
        zoonProperty.setType(SinergiaProperty.ZoonPropertyType.valueOf(inputRequest.getType().toUpperCase()));
        zoonProperty.setValidator(inputRequest.getValidator());
        zoonProperty.setListener(inputRequest.getListener());
        zoonProperty.setSearchable(inputRequest.isSearchable());
        zoonProperty.setSortable(inputRequest.isSortable());
        zoonProperty.setTableColumn(inputRequest.isTableColumn());
        zoonProperty.setLookupTableColumn(inputRequest.isLookupTableColumn());
        zoonProperty.setMultiple(inputRequest.getMultiple());
        zoonProperty.setMultipleLookup(inputRequest.getMultipleLookup());
        zoonProperty.setCreateAction(inputRequest.getCreateAction());
        zoonProperty.setIncludeDescendant(inputRequest.getIncludeDescendant());
        zoonProperty.setFilters(inputRequest.getFilters());
        zoonProperty.setDatePattern(inputRequest.getDatePattern());
        zoonProperty.setStringValue(inputRequest.getStringValue());
        zoonProperty.setId(stringToObjectId(inputRequest.getId()));
        zoonProperty.setRuleValueId(stringToObjectId(inputRequest.getRuleValueId()));
        zoonProperty.setRuleValueDisplayName(inputRequest.getRuleValueDisplayName());

        switch (SinergiaProperty.ZoonPropertyType.valueOf(inputRequest.getType().toUpperCase())) {
            case BOOLEAN:
                zoonProperty.setOption(SinergiaProperty.ZoonPropertyOption.NONE);
                break;
            case DATE:
                zoonProperty.setDatePattern(inputRequest.getDatePattern());
                break;
            case WEAKREFERENCE:
                if (inputRequest.getEntityReferenceList() != null) {
                    zoonProperty.setEntityReferenceList(new ArrayList<>(inputRequest.getEntityReferenceList().stream().map(referenceMapper::inputRequestObj2DomainObj).toList()));
                } else {
                    zoonProperty.setEntityReferenceList(new ArrayList<>());
                }
                zoonProperty.setMultipleLookup(inputRequest.getMultipleLookup());
                zoonProperty.setCreateAction(inputRequest.getCreateAction());
                zoonProperty.setIncludeDescendant(inputRequest.getIncludeDescendant());
                zoonProperty.setMultiple(inputRequest.getMultiple());
                zoonProperty.setFilters(inputRequest.getFilters());
                break;
            default:
                zoonProperty.setOption(SinergiaProperty.ZoonPropertyOption.valueOf(inputRequest.getOption().toUpperCase()));
                break;
        }
        zoonProperty.setModificationDate(inputRequest.getModificationDate());
        zoonProperty.setCreationDate(inputRequest.getCreationDate());
        zoonProperty.setModificationUser(inputRequest.getModificationUser());
        zoonProperty.setCreationUser(inputRequest.getCreationUser());

        return zoonProperty;
    }

    @Override
    public SinergiaPropertyDTO domainObj2InputRequestObj(SinergiaProperty domainObject) {

        SinergiaPropertyDTO zoonPropertyDTO = new SinergiaPropertyDTO();
        zoonPropertyDTO.setId(objectIdToString(domainObject.getId()));
        zoonPropertyDTO.setEntityId(objectIdToString(domainObject.getEntityId()));
        zoonPropertyDTO.setStructuredId(objectIdToString(domainObject.getStructuredId()));
        zoonPropertyDTO.setPropertyName(domainObject.getPropertyName());
        zoonPropertyDTO.setLabelIT(domainObject.getLabel().getIt());
        zoonPropertyDTO.setLabelEN(domainObject.getLabel().getEn());
        zoonPropertyDTO.setPlaceholderIT(domainObject.getPlaceholder().getIt());
        zoonPropertyDTO.setPlaceholderEN(domainObject.getPlaceholder().getEn());
        zoonPropertyDTO.setType(domainObject.getType().name().toUpperCase());
        zoonPropertyDTO.setWidget(domainObject.getWidget().name().toLowerCase());
        zoonPropertyDTO.setDatePattern(domainObject.getDatePattern());
        if (domainObject.getEntityReferenceList() != null) {
            zoonPropertyDTO.setEntityReferenceList(new ArrayList<>(domainObject.getEntityReferenceList().stream().map(referenceMapper::domainObj2InputRequestObj).toList()));
        } else {
            zoonPropertyDTO.setEntityReferenceList(new ArrayList<>());
        }
        zoonPropertyDTO.setMultipleLookup(domainObject.getMultipleLookup());
        zoonPropertyDTO.setCreateAction(domainObject.getCreateAction());
        zoonPropertyDTO.setIncludeDescendant(domainObject.getIncludeDescendant());
        zoonPropertyDTO.setMultiple(domainObject.getMultiple());
        zoonPropertyDTO.setFilters(domainObject.getFilters());
        zoonPropertyDTO.setOption(domainObject.getOption().name().toUpperCase());
        zoonPropertyDTO.setStringValue(domainObject.getStringValue());
        zoonPropertyDTO.setRuleValueId(objectIdToString(domainObject.getRuleValueId()));
        zoonPropertyDTO.setRuleValueDisplayName(domainObject.getRuleValueDisplayName());
        zoonPropertyDTO.setStringValue(domainObject.getStringValue());
        zoonPropertyDTO.setValidator(domainObject.getValidator());
        zoonPropertyDTO.setListener(domainObject.getListener());
        zoonPropertyDTO.setSearchable(domainObject.isSearchable());
        zoonPropertyDTO.setSortable(domainObject.isSortable());
        zoonPropertyDTO.setTableColumn(domainObject.isTableColumn());
        zoonPropertyDTO.setLookupTableColumn(domainObject.isLookupTableColumn());
        zoonPropertyDTO.setCreationDate(domainObject.getCreationDate());
        zoonPropertyDTO.setModificationDate(domainObject.getModificationDate());
        zoonPropertyDTO.setCreationUser(domainObject.getCreationUser());
        zoonPropertyDTO.setModificationUser(domainObject.getModificationUser());
        zoonPropertyDTO.setSystemProperty(it.csa.sinergia.engine.domain.utils.SystemProperties.isSystemId(domainObject.getId()));

        return zoonPropertyDTO;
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
