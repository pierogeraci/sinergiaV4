package it.csa.sinergia.engine.domain.event.listener;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cloudevents.CloudEvent;
import io.cloudevents.CloudEventData;
import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.application.outputport.SinergiaAsyncEventListener;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaApplicationRoleEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.SinergiaApplicationRole;
import it.csa.sinergia.engine.domain.utils.ConstEvent;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.ID_ORGANIZATION;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ITEM_ID;
import static it.csa.sinergia.engine.domain.utils.ConstEvent.*;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.SYNC_SESSION;


@Slf4j
@RequiredArgsConstructor
public class ApplicationRoleListener implements SinergiaAsyncEventListener<RegisterSinergiaApplicationRoleEvent> {

    private final RestTemplateService restTemplateService;
    private final EventStoreOutputPort eventStoreAdapter;
    private final ConstEvent constEvent;

    @Override
    public void onAsyncApplicationEvent(RegisterSinergiaApplicationRoleEvent event) {
        String tenantId = event.getTenantId();
        CloudEvent cloudEvent = event.getCloudEvent();
        try {
            String eventType = cloudEvent.getType();
            CloudEventData data = cloudEvent.getData();
            ObjectMapper mapper = new ObjectMapper();
            SinergiaApplicationRole role = mapper.readValue((JsonParser) data, SinergiaApplicationRole.class);
            final String urlCoreRoleDefinition = constEvent.getUrlCoreRoleDefinition();
            switch (eventType) {
                case ZOON_APPLICATION_ROLE_CREATED, ZOON_APPLICATION_ROLE_UPDATED -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put(PROPERTY_ITEM_ID, role.getId());
                    Map<String, String> headers = new HashMap<>();
                    headers.put(ID_ORGANIZATION, tenantId);
                    headers.put(SYNC_SESSION, new Timestamp(new Date().getTime()).toString());
                    restTemplateService.put(urlCoreRoleDefinition, headers, body, Object.class);
                }
                case ZOON_APPLICATION_ROLE_DELETED -> {
                    Map<String, String> headers = new HashMap<>();
                    headers.put(PROPERTY_ITEM_ID, role.getId().toString());
                    headers.put(ID_ORGANIZATION, tenantId);
                    restTemplateService.delete(urlCoreRoleDefinition, headers);
                }
                default ->
                        throw new BusinessRuleViolationException("Invalid Event Type", BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE);
            }

            eventStoreAdapter.updateEventAsProcessed(cloudEvent.getId(), tenantId);

        } catch (Exception e) {
            log.error("Error procesando RegisterZoonApplicationRoleEvent: {}", e.getMessage(), e);
            eventStoreAdapter.updateEventAsInError(cloudEvent.getId(), tenantId);
            throw new TechnicalException("Error procesando RegisterZoonApplicationRoleEvent", TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE, e);
        }
    }
}
