package it.csa.sinergia.engine.domain.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.cloudevents.CloudEvent;
import io.cloudevents.core.builder.CloudEventBuilder;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;

public class RegisterSinergiaEntityEvent extends SinergiaEvent {

    private final String entityId;

    public RegisterSinergiaEntityEvent(Object source, SinergiaEntity sinergiaEntity, String sourceUri, String type, String tenantId, String currentUser) {
        super(source, sinergiaEntity, sourceUri, type, tenantId, currentUser);
        this.entityId = sinergiaEntity == null || sinergiaEntity.getId() == null
                ? null
                : sinergiaEntity.getId().toHexString();
        setCloudEvent(addEntityIdMetadata(getCloudEvent(), entityId));
    }

    public RegisterSinergiaEntityEvent(Object source, CloudEvent cloudEvent, String entityId,
                                   String tenantId, String currentUser) {
        super(source, cloudEvent, tenantId, currentUser);
        this.entityId = entityId;
        setCloudEvent(addEntityIdMetadata(cloudEvent, entityId));
    }

    public String getEntityId() {
        return entityId;
    }

    private CloudEvent addEntityIdMetadata(CloudEvent event, String entityId) {
        if (event == null || event.getData() == null || entityId == null) {
            return event;
        }
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            ObjectNode payload = (ObjectNode) objectMapper.readTree(event.getData().toBytes());
            payload.put("syncEntityId", entityId);
            return CloudEventBuilder.v1()
                    .withId(event.getId())
                    .withSource(event.getSource())
                    .withType(event.getType())
                    .withDataContentType(event.getDataContentType() == null
                            ? "application/json"
                            : event.getDataContentType())
                    .withData(objectMapper.writeValueAsBytes(payload))
                    .build();
        } catch (Exception e) {
            throw new IllegalArgumentException("Unable to add the entity ID to its synchronization event", e);
        }
    }
}
