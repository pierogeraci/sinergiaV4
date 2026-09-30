package it.hndigee.zoonengine.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cloudevents.CloudEvent;
import io.cloudevents.core.builder.CloudEventBuilder;
import it.hndigee.zoonengine.application.outputport.EventHandler;
import it.hndigee.zoonengine.application.outputport.EventStoreOutputPort;
import it.hndigee.zoonengine.domain.event.RegisterZoonEntityEvent;
import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.infrastructure.persistence.entity.EventDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ZoonEntitySyncStatusDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Date;
import java.util.Optional;
import java.util.Map;
import java.util.stream.Collectors;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonEntityResponseDTO;
import java.util.List;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_ERROR_CODE;

/**
 * Reads and safely retries the latest persisted entity-to-Client synchronization event.
 * Retrying republishes the stored event with its original ID and payload; it does not
 * write or version the entity again.
 */
@Service
public class ZoonEntitySyncService {

    private final EventStoreOutputPort eventStore;
    private final EventHandler eventHandler;
    private final ObjectMapper objectMapper;

    public ZoonEntitySyncService(EventStoreOutputPort eventStore, EventHandler eventHandler) {
        this.eventStore = eventStore;
        this.eventHandler = eventHandler;
        this.objectMapper = new ObjectMapper()
                .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                .registerModule(new com.fasterxml.jackson.datatype.jdk8.Jdk8Module());
    }

    public ZoonEntitySyncStatusDTO getStatus(ObjectId entityId, String entityName, String tenantId) {
        return toStatus(eventStore.findLatestZoonEntityEvent(entityId, entityName, tenantId));
    }

    public void attachStatuses(List<ZoonEntityResponseDTO> entities, String tenantId) {
        Map<String, String> names = entities.stream().collect(Collectors.toMap(
                ZoonEntityResponseDTO::getId, ZoonEntityResponseDTO::getEntityName, (a, b) -> a));
        Map<String, EventDocument> events = eventStore.findLatestZoonEntityEvents(names, tenantId);
        entities.forEach(entity -> entity.setSyncStatus(
                toStatus(Optional.ofNullable(events.get(entity.getId()))).status()));
    }

    public ZoonEntitySyncStatusDTO retry(
            ObjectId entityId, String entityName, String tenantId, String currentUser) {
        EventDocument latestEvent = eventStore.findLatestZoonEntityEvent(entityId, entityName, tenantId)
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "No synchronization event exists for entity " + entityId,
                        BUSINESS_RULE_VIOLATION_ERROR_CODE));

        if (latestEvent.getStatus() != EventDocument.EventStatus.ERROR) {
            throw new BusinessRuleViolationException(
                    "Only the latest failed synchronization can be retried",
                    BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }

        EventDocument claimedEvent = eventStore.claimZoonEntityEventForRetry(
                        latestEvent.getCloudEventId(), entityId.toHexString(), tenantId)
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "The failed synchronization has already been retried or superseded",
                        BUSINESS_RULE_VIOLATION_ERROR_CODE));

        try {
            CloudEvent cloudEvent = CloudEventBuilder.v1()
                    .withId(claimedEvent.getCloudEventId())
                    .withSource(URI.create("/api/zoonentity/" + entityId + "/sync/retry"))
                    .withType(claimedEvent.getType())
                    .withDataContentType("application/json")
                    .withData(objectMapper.writeValueAsBytes(withEntityIdMetadata(claimedEvent.getData(), entityId)))
                    .build();

            eventHandler.publishEvent(new RegisterZoonEntityEvent(
                    this, cloudEvent, entityId.toHexString(), tenantId, currentUser));
        } catch (Exception e) {
            eventStore.updateEventAsInError(
                    claimedEvent.getCloudEventId(), tenantId, safeErrorMessage(e));
            throw new IllegalStateException("Unable to retry entity synchronization", e);
        }

        return toStatus(Optional.of(claimedEvent));
    }

    private Object withEntityIdMetadata(Object data, ObjectId entityId) {
        com.fasterxml.jackson.databind.JsonNode payload = objectMapper.valueToTree(data);
        if (!payload.isObject()) {
            throw new IllegalArgumentException("Stored entity synchronization event has no object payload");
        }
        ((com.fasterxml.jackson.databind.node.ObjectNode) payload)
                .put("syncEntityId", entityId.toHexString());
        return payload;
    }

    private ZoonEntitySyncStatusDTO toStatus(Optional<EventDocument> event) {
        if (event.isEmpty()) {
            return new ZoonEntitySyncStatusDTO("UNKNOWN", null, null, null);
        }
        EventDocument document = event.get();
        Date lastAttemptDate = document.getModificationDate() != null
                ? document.getModificationDate()
                : document.getCreationDate();
        return new ZoonEntitySyncStatusDTO(
                document.getStatus() == null ? "UNKNOWN" : document.getStatus().name(),
                document.getCloudEventId(),
                lastAttemptDate,
                document.getErrorMessage());
    }

    private String safeErrorMessage(Exception exception) {
        String message = exception.getMessage() == null
                ? exception.getClass().getSimpleName()
                : exception.getMessage();
        message = message.replaceAll("[\\r\\n]+", " ");
        return message.length() > 300 ? message.substring(0, 300) : message;
    }
}