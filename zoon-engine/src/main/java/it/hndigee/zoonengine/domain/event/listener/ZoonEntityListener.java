package it.hndigee.zoonengine.domain.event.listener;


import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.cloudevents.CloudEvent;
import io.cloudevents.CloudEventData;
import it.hndigee.zoonengine.application.outputport.EventStoreOutputPort;
import it.hndigee.zoonengine.application.outputport.ZoonAsyncEventListener;
import it.hndigee.zoonengine.domain.event.RegisterZoonEntityEvent;
import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.domain.model.ZoonContent;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.model.ZoonProperty;
import it.hndigee.zoonengine.domain.utils.ConstEvent;
import it.hndigee.zoonengine.infrastructure.rest.adapter.RestTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.*;
import static it.hndigee.zoonengine.domain.utils.ConstEvent.*;


@Slf4j
@RequiredArgsConstructor
public class ZoonEntityListener implements ZoonAsyncEventListener<RegisterZoonEntityEvent> {

    private final RestTemplateService restTemplateService;
    private final EventStoreOutputPort eventStoreAdapter;
    private final ConstEvent constEvent;

    @Override
    public void onAsyncApplicationEvent(RegisterZoonEntityEvent event) {
        String tenantId = event.getTenantId();
        CloudEvent cloudEvent = event.getCloudEvent();

        try {
            String eventType = cloudEvent.getType();
            CloudEventData data = cloudEvent.getData();
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            objectMapper.registerModule(new com.fasterxml.jackson.datatype.jdk8.Jdk8Module());
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            // I dati del CloudEvent sono serializzati come byte JSON (vedi ZoonEvent):
            // il cast a JsonParser fallirebbe sempre con ClassCastException a runtime.
            com.fasterxml.jackson.databind.JsonNode eventData = objectMapper.readTree(data.toBytes());
            ZoonEntity zoonEntity = objectMapper.treeToValue(eventData, ZoonEntity.class);
            if (eventData.hasNonNull("syncEntityId")) {
                zoonEntity.setId(new ObjectId(eventData.get("syncEntityId").asText()));
            }
            switch (eventType) {
                case ZOON_ENTITY_CREATED, ZOON_ENTITY_UPDATED -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put(ENTITY_ID, zoonEntity.getId());
                    body.put(ENTITY_TYPE, zoonEntity.getEntityName());
                    body.put("creatable", zoonEntity.isCreatable());
                    // Gerarchia a cartelle (Fase 8): il Client instrada le entità cartella verso
                    // una pagina dedicata invece della lista standard.
                    body.put("zoonFolder", zoonEntity.isZoonFolder());
                    // Invia anche le definizioni delle proprietà: servono a zoon-entity per
                    // costruire fieldset e componenti della form (le entità engine-native
                    // non esistono nel JCR, quindi mapEntity non può recuperarle da lì).
                    body.put("properties", buildPropertiesPayload(zoonEntity));
                    body.put("assets", buildAssetsPayload(zoonEntity));
                    Map<String, String> header = new HashMap<>();
                    header.put(ID_ORGANIZATION, tenantId);
                    restTemplateService.put(constEvent.getUrlEntityZoonEntity(), header, body, Object.class);
                }
                case ZOON_ENTITY_DELETED -> {
                    Map<String, String> header = new HashMap<>();
                    header.put(ENTITY_ID, zoonEntity.getId().toString());
                    header.put(ENTITY_TYPE, zoonEntity.getEntityName());
                    header.put(ID_ORGANIZATION, tenantId);
                    restTemplateService.delete(constEvent.getUrlEntityZoonEntity(), header);
                }
                default ->
                        throw new BusinessRuleViolationException("Invalid Event Type", BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE);
            }

            eventStoreAdapter.updateEventAsProcessed(cloudEvent.getId(), tenantId);


        } catch (Exception e) {
            log.error("Error procesando RegisterZoonEntityEvent: {}", e.getMessage(), e);
            String errorMessage = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            errorMessage = errorMessage.replaceAll("[\\r\\n]+", " ");
            if (errorMessage.length() > 300) {
                errorMessage = errorMessage.substring(0, 300);
            }
            eventStoreAdapter.updateEventAsInError(cloudEvent.getId(), tenantId, errorMessage);
            throw new TechnicalException("Error procesando RegisterZoonEntityEvent", TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE, e);
        }
    }

    /**
     * Costruisce il payload delle proprietà dell'entità da inviare a zoon-entity.
     * Serve per creare fieldset e componenti della form per le entità engine-native,
     * che non sono presenti nel JCR.
     */
    private List<Map<String, Object>> buildPropertiesPayload(ZoonEntity zoonEntity) {
        List<Map<String, Object>> propertyList = new ArrayList<>();
        if (zoonEntity.getProperties() == null) {
            return propertyList;
        }
        for (ZoonProperty property : zoonEntity.getProperties()) {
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
            propertyMap.put("datePattern", property.getDatePattern());
            propertyMap.put("searchable", property.isSearchable());
            propertyMap.put("tableColumn", property.isTableColumn());
            propertyMap.put("sortable", property.isSortable());
            propertyMap.put("multiple", Boolean.TRUE.equals(property.getMultiple()));
            propertyList.add(propertyMap);
        }
        return propertyList;
    }

    private List<Map<String, Object>> buildAssetsPayload(ZoonEntity zoonEntity) {
        List<Map<String, Object>> assetList = new ArrayList<>();
        if (zoonEntity.getContents() == null) {
            return assetList;
        }
        for (ZoonContent content : zoonEntity.getContents()) {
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
