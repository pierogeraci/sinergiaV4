package it.csa.sinergia.engine.infrastructure.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.event.SinergiaEvent;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import org.springframework.stereotype.Component;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.ERROR_MAPPING_ZOON_EVENT_ERROR_CODE;

@Component
public class EventMapper implements DomainObj2OutputObjMapper<SinergiaEvent, EventDocument> {

    @Override
    public EventDocument domainObj2OutputObject(SinergiaEvent zoonEvent) {

        EventDocument eventDocument = new EventDocument();
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            eventDocument.setCloudEventId(zoonEvent.getCloudEvent().getId());
            eventDocument.setTenantId(zoonEvent.getTenantId());
            eventDocument.setType(zoonEvent.getCloudEvent().getType());
            if (zoonEvent instanceof RegisterSinergiaEntityEvent entityEvent) {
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
    public SinergiaEvent outputObj2DomainObj(EventDocument entity) {
        throw new UnsupportedOperationException("Method not implemented");
    }
}


