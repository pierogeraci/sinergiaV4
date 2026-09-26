package it.hndigee.zoonengine.infrastructure.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.hndigee.zoonengine.domain.event.RegisterZoonEntityEvent;
import it.hndigee.zoonengine.domain.event.ZoonEvent;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import it.hndigee.zoonengine.infrastructure.persistence.entity.EventDocument;
import org.springframework.stereotype.Component;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.ERROR_MAPPING_ZOON_EVENT_ERROR_CODE;

@Component
public class EventMapper implements DomainObj2OutputObjMapper<ZoonEvent, EventDocument> {

    @Override
    public EventDocument domainObj2OutputObject(ZoonEvent zoonEvent) {

        EventDocument eventDocument = new EventDocument();
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            eventDocument.setCloudEventId(zoonEvent.getCloudEvent().getId());
            eventDocument.setTenantId(zoonEvent.getTenantId());
            eventDocument.setType(zoonEvent.getCloudEvent().getType());
            if (zoonEvent instanceof RegisterZoonEntityEvent entityEvent) {
                eventDocument.setEntityId(entityEvent.getEntityId());
            }
            if (zoonEvent.getCloudEvent().getData() != null) {
                eventDocument.setData(objectMapper.readValue(zoonEvent.getCloudEvent().getData().toBytes(), Object.class));
            } else {
                eventDocument.setData(null);
            }
        } catch (Exception e) {
            throw new TechnicalException("Error mapping ZoonEvent to EventDocument caused by " + e.getMessage(), ERROR_MAPPING_ZOON_EVENT_ERROR_CODE, e);
        }
        return eventDocument;
    }

    @Override
    public ZoonEvent outputObj2DomainObj(EventDocument entity) {
        throw new UnsupportedOperationException("Method not implemented");
    }
}


