package it.hndigee.zoonengine.domain.event.listener;


import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cloudevents.CloudEvent;
import io.cloudevents.CloudEventData;
import it.hndigee.zoonengine.application.outputport.EventStoreOutputPort;
import it.hndigee.zoonengine.application.outputport.ZoonAsyncEventListener;
import it.hndigee.zoonengine.domain.event.RegisterZoonEntityEvent;
import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.utils.ConstEvent;
import it.hndigee.zoonengine.infrastructure.rest.adapter.RestTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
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
            ZoonEntity zoonEntity = objectMapper.readValue((JsonParser) data, ZoonEntity.class);
            switch (eventType) {
                case ZOON_ENTITY_CREATED, ZOON_ENTITY_UPDATED -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put(ENTITY_ID, zoonEntity.getId());
                    body.put(ENTITY_TYPE, zoonEntity.getEntityName());
                    body.put("creatable", zoonEntity.isCreatable());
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
            eventStoreAdapter.updateEventAsInError(cloudEvent.getId(), tenantId);
            throw new TechnicalException("Error procesando RegisterZoonEntityEvent", TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE, e);
        }
    }
}
