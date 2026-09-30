package it.hndigee.zoonengine.domain.event.listener;


import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cloudevents.CloudEvent;
import io.cloudevents.CloudEventData;
import it.hndigee.zoonengine.application.outputport.EventStoreOutputPort;
import it.hndigee.zoonengine.application.outputport.ZoonAsyncEventListener;
import it.hndigee.zoonengine.domain.event.ZoonUserEvent;
import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.domain.model.UserModel;
import it.hndigee.zoonengine.domain.utils.ConstEvent;
import it.hndigee.zoonengine.infrastructure.rest.adapter.RestTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.*;
import static it.hndigee.zoonengine.domain.utils.ConstEvent.*;
import static it.hndigee.zoonengine.domain.utils.ConstResponse.SYNC_SESSION;

@Slf4j
@RequiredArgsConstructor
public class UserListener implements ZoonAsyncEventListener<ZoonUserEvent> {

    private final RestTemplateService restTemplateService;
    private final EventStoreOutputPort eventStoreAdapter;
    private final ConstEvent constEvent;

    @Override
    public void onAsyncApplicationEvent(ZoonUserEvent event) {
        String tenantId = event.getTenantId();
        CloudEvent cloudEvent = event.getCloudEvent();
        try {
            String eventType = cloudEvent.getType();
            CloudEventData data = cloudEvent.getData();
            ObjectMapper mapper = new ObjectMapper();
            UserModel userModel = mapper.readValue((JsonParser) data, UserModel.class);
            final String urlCoreUsers = constEvent.getUrlCoreUsers();
            switch (eventType) {
                case CREATE, UPDATE -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put(PROPERTY_ITEM_ID, userModel.getId());
                    body.put(USERNAME, userModel.getUsername());
                    body.put(EMAIL_ADDRESS, userModel.getEmail());
                    Map<String, String> header = new HashMap<>();
                    header.put(ID_ORGANIZATION, tenantId);
                    header.put(SYNC_SESSION, new Timestamp(new Date().getTime()).toString());
                    restTemplateService.put(urlCoreUsers, header, body, Object.class);
                }
                case DELETE -> {
                    Map<String, String> header = new HashMap<>();
                    header.put(PROPERTY_ITEM_ID, userModel.getId());
                    header.put(ID_ORGANIZATION, tenantId);
                    restTemplateService.delete(urlCoreUsers, header);
                }
                default ->
                        throw new BusinessRuleViolationException("Invalid Event Type", BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE);
            }

            eventStoreAdapter.updateEventAsProcessed(cloudEvent.getId(), tenantId);

        } catch (Exception e) {
            log.error("Error procesando ZoonUserEvent: {}", e.getMessage(), e);
            eventStoreAdapter.updateEventAsInError(cloudEvent.getId(), tenantId);
            throw new TechnicalException("Error procesando ZoonUserEvent", TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE, e);
        }
    }

}
