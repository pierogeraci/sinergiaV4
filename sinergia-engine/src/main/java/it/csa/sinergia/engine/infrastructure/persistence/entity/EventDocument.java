package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class EventDocument extends BaseSinergiaDocument {

    private String cloudEventId;
    private Object data;
    private EventStatus status;
    private String type;
    private String entityId;
    private String errorMessage;

    public enum EventStatus {
        PENDING,
        PROCESSED,
        ERROR
    }
}

