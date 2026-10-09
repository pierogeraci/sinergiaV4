package it.csa.sinergia.engine.domain.event.listener;


import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.cloudevents.CloudEvent;
import io.cloudevents.CloudEventData;
import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.application.outputport.SinergiaAsyncEventListener;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.utils.ConstEvent;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstEvent.*;


@Slf4j
@RequiredArgsConstructor
public class SinergiaEntityListener implements SinergiaAsyncEventListener<RegisterSinergiaEntityEvent> {

    private final RestTemplateService restTemplateService;
    private final EventStoreOutputPort eventStoreAdapter;
    private final ConstEvent constEvent;

    @Override
    public void onAsyncApplicationEvent(RegisterSinergiaEntityEvent event) {
        String tenantId = event.getTenantId();
        CloudEvent cloudEvent = event.getCloudEvent();

        try {
            String eventType = cloudEvent.getType();
            CloudEventData data = cloudEvent.getData();
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            objectMapper.registerModule(new com.fasterxml.jackson.datatype.jdk8.Jdk8Module());
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            // I dati del CloudEvent sono serializzati come byte JSON (vedi SinergiaEvent):
            // il cast a JsonParser fallirebbe sempre con ClassCastException a runtime.
            com.fasterxml.jackson.databind.JsonNode eventData = objectMapper.readTree(data.toBytes());
            SinergiaEntity sinergiaEntity = objectMapper.treeToValue(eventData, SinergiaEntity.class);
            if (eventData.hasNonNull("syncEntityId")) {
                sinergiaEntity.setId(new ObjectId(eventData.get("syncEntityId").asText()));
            }
            switch (eventType) {
                case ZOON_ENTITY_CREATED, ZOON_ENTITY_UPDATED -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put(ENTITY_ID, sinergiaEntity.getId().toHexString());
                    body.put(ENTITY_TYPE, sinergiaEntity.getEntityName());
                    body.put("creatable", sinergiaEntity.isCreatable());
                    // Gerarchia a cartelle (Fase 8): il Client instrada le entità cartella verso
                    // una pagina dedicata invece della lista standard.
                    body.put("sinergiaFolder", sinergiaEntity.isSinergiaFolder());
                    // Invia anche le definizioni delle proprietà: servono a zoon-entity per
                    // costruire fieldset e componenti della form (le entità engine-native
                    // non esistono nel JCR, quindi mapEntity non può recuperarle da lì).
                    body.put("properties", buildPropertiesPayload(sinergiaEntity));
                    body.put("assets", buildAssetsPayload(sinergiaEntity));
                    Map<String, String> header = new HashMap<>();
                    header.put(ID_ORGANIZATION, tenantId);
                    restTemplateService.put(constEvent.getUrlEntitySinergiaEntity(), header, body, Object.class);
                }
                case ZOON_ENTITY_DELETED -> {
                    Map<String, String> header = new HashMap<>();
                    header.put(ENTITY_ID, sinergiaEntity.getId().toString());
                    header.put(ENTITY_TYPE, sinergiaEntity.getEntityName());
                    header.put(ID_ORGANIZATION, tenantId);
                    restTemplateService.delete(constEvent.getUrlEntitySinergiaEntity(), header);
                }
                default ->
                        throw new BusinessRuleViolationException("Invalid Event Type", BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE);
            }

            eventStoreAdapter.updateEventAsProcessed(cloudEvent.getId(), tenantId);


        } catch (Exception e) {
            log.error("Error procesando RegisterSinergiaEntityEvent: {}", e.getMessage(), e);
            String errorMessage = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            errorMessage = errorMessage.replaceAll("[\\r\\n]+", " ");
            if (errorMessage.length() > 300) {
                errorMessage = errorMessage.substring(0, 300);
            }
            eventStoreAdapter.updateEventAsInError(cloudEvent.getId(), tenantId, errorMessage);
            throw new TechnicalException("Error procesando RegisterSinergiaEntityEvent", TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE, e);
        }
    }

    /**
     * Costruisce il payload delle proprietà dell'entità da inviare a zoon-entity.
     * Serve per creare fieldset e componenti della form per le entità engine-native,
     * che non sono presenti nel JCR.
     */
    private List<Map<String, Object>> buildPropertiesPayload(SinergiaEntity sinergiaEntity) {
        List<Map<String, Object>> propertyList = new ArrayList<>();
        if (sinergiaEntity.getProperties() == null) {
            return propertyList;
        }
        for (SinergiaProperty property : sinergiaEntity.getProperties()) {
            // Le sotto-proprietà strutturate non sono gestite dal fallback
            if (property == null || property.getStructuredId() != null) {
                continue;
            }
            Map<String, Object> propertyMap = new HashMap<>();
            propertyMap.put("name", property.getPropertyName());
            propertyMap.put("labelIt", property.getLabel() != null && property.getLabel().getIt() != null ? property.getLabel().getIt() : property.getPropertyName());
            propertyMap.put("labelEn", property.getLabel() != null && property.getLabel().getEn() != null ? property.getLabel().getEn() : property.getPropertyName());
            propertyMap.put("placeholderIt", property.getPlaceholder() != null && property.getPlaceholder().getIt() != null ? property.getPlaceholder().getIt() : "");
            propertyMap.put("placeholderEn", property.getPlaceholder() != null && property.getPlaceholder().getEn() != null ? property.getPlaceholder().getEn() : "");
            propertyMap.put("type", property.getType() != null ? property.getType().name().toLowerCase() : "string");
            propertyMap.put("widget", property.getWidget() != null ? property.getWidget().name().toLowerCase() : "textbox");
            propertyMap.put("validator", property.getValidator());
            propertyMap.put("option", property.getOption() == null ? "none" : property.getOption().name().toLowerCase());
            propertyMap.put("stringValue", property.getStringValue());
            propertyMap.put("datePattern", property.getDatePattern());
            propertyMap.put("searchable", property.isSearchable());
            propertyMap.put("tableColumn", property.isTableColumn());
            propertyMap.put("sortable", property.isSortable());
            propertyMap.put("multiple", Boolean.TRUE.equals(property.getMultiple()));
            propertyList.add(propertyMap);
        }
        return propertyList;
    }

    private List<Map<String, Object>> buildAssetsPayload(SinergiaEntity sinergiaEntity) {
        List<Map<String, Object>> assetList = new ArrayList<>();
        if (sinergiaEntity.getContents() == null) {
            return assetList;
        }
        for (SinergiaContent content : sinergiaEntity.getContents()) {
            // Referenced contents belong to the hierarchy, never to the embedded-file form.
            if (content == null || Boolean.TRUE.equals(content.getByReference())
                    || content.getContent() == null || content.getContent().getName() == null) {
                continue;
            }
            Map<String, Object> assetMap = new HashMap<>();
            assetMap.put("name", content.getContent().getName());
            assetMap.put("labelIt", content.getLabel() != null && content.getLabel().getIt() != null
                    ? content.getLabel().getIt() : content.getContent().getLabelIT());
            assetMap.put("labelEn", content.getLabel() != null && content.getLabel().getEn() != null
                    ? content.getLabel().getEn() : content.getContent().getLabelEN());
            assetMap.put("multiple", Boolean.TRUE.equals(content.getMultiple()));
            assetList.add(assetMap);
        }
        return assetList;
    }
}
