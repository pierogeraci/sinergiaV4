package it.csa.sinergia.engine.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cloudevents.CloudEvent;
import io.cloudevents.core.builder.CloudEventBuilder;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.infrastructure.persistence.entity.EventDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.SinergiaEntitySyncStatusDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Date;
import java.util.Optional;
import java.util.Map;
import java.util.stream.Collectors;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO;
import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_ERROR_CODE;

/**
 * Reads and safely retries the latest persisted entity-to-Client synchronization event.
 * Retrying republishes the stored event with its original ID and payload; it does not
 * write or version the entity again.
 */
@Service
public class SinergiaEntitySyncService {

    private final EventStoreOutputPort eventStore;
    private final EventHandler eventHandler;
    private final ObjectMapper objectMapper;

    public SinergiaEntitySyncService(EventStoreOutputPort eventStore, EventHandler eventHandler) {
        this.eventStore = eventStore;
        this.eventHandler = eventHandler;
        this.objectMapper = new ObjectMapper()
                .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                .registerModule(new com.fasterxml.jackson.datatype.jdk8.Jdk8Module());
    }

    public SinergiaEntitySyncStatusDTO getStatus(ObjectId entityId, String entityName, String tenantId) {
        return toStatus(eventStore.findLatestSinergiaEntityEvent(entityId, entityName, tenantId));
    }

    public void attachStatuses(List<SinergiaEntityResponseDTO> entities, String tenantId) {
        Map<String, String> names = entities.stream().collect(Collectors.toMap(
                SinergiaEntityResponseDTO::getId, SinergiaEntityResponseDTO::getEntityName, (a, b) -> a));
        Map<String, EventDocument> events = eventStore.findLatestSinergiaEntityEvents(names, tenantId);
        entities.forEach(entity -> entity.setSyncStatus(
                toStatus(Optional.ofNullable(events.get(entity.getId()))).status()));
    }

    public SinergiaEntitySyncStatusDTO retry(
            ObjectId entityId, String entityName, String tenantId, String currentUser) {
        EventDocument latestEvent = eventStore.findLatestSinergiaEntityEvent(entityId, entityName, tenantId)
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "No synchronization event exists for entity " + entityId,
                        BUSINESS_RULE_VIOLATION_ERROR_CODE));

        if (latestEvent.getStatus() != EventDocument.EventStatus.ERROR) {
            throw new BusinessRuleViolationException(
                    "Only the latest failed synchronization can be retried",
                    BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }

        EventDocument claimedEvent = eventStore.claimSinergiaEntityEventForRetry(
                        latestEvent.getCloudEventId(), entityId.toHexString(), tenantId)
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "The failed synchronization has already been retried or superseded",
                        BUSINESS_RULE_VIOLATION_ERROR_CODE));

        try {
            CloudEvent cloudEvent = CloudEventBuilder.v1()
                    .withId(claimedEvent.getCloudEventId())
                    .withSource(URI.create("/api/sinergiaentity/" + entityId + "/sync/retry"))
                    .withType(claimedEvent.getType())
                    .withDataContentType("application/json")
                    .withData(objectMapper.writeValueAsBytes(withEntityIdMetadata(claimedEvent.getData(), entityId)))
                    .build();

            eventHandler.publishEvent(new RegisterSinergiaEntityEvent(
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

    private SinergiaEntitySyncStatusDTO toStatus(Optional<EventDocument> event) {
        if (event.isEmpty()) {
            return new SinergiaEntitySyncStatusDTO("UNKNOWN", null, null, null);
        }
        EventDocument document = event.get();
        Date lastAttemptDate = document.getModificationDate() != null
                ? document.getModificationDate()
                : document.getCreationDate();
        return new SinergiaEntitySyncStatusDTO(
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