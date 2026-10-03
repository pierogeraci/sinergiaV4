package it.csa.sinergia.engine.domain.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.cloudevents.CloudEvent;
import io.cloudevents.core.builder.CloudEventBuilder;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;

import java.net.URI;
import java.util.UUID;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;


@Getter
@Setter
public class SinergiaEvent<T> extends ApplicationEvent {

    private CloudEvent cloudEvent;
    private String tenantId;
    private String username;

    public SinergiaEvent(Object source, T body, String sourceUri, String type, String tenantId, String username) {

        super(source);

        if (tenantId == null ) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        if (username == null) {
            throw new IllegalArgumentException(USERNAME_NULL_ERROR_CODE);
        }

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.registerModule(new com.fasterxml.jackson.datatype.jdk8.Jdk8Module());
        try {
            cloudEvent = CloudEventBuilder.v1()
                    .withId(UUID.randomUUID().toString())
                    .withSource(URI.create(sourceUri))
                    .withType(type)
                    .withDataContentType("application/json")
                    .withData(objectMapper.writeValueAsBytes(body))
                    .build();
        } catch (Exception e) {
            throw new TechnicalException("Technical error on ZoonEventCreation" + e.getMessage(), ERROR_ZOON_EVENT_CREATION_ERROR_CODE, e);
        }
        this.tenantId = tenantId;
        this.username = username;
    }

    public SinergiaEvent(Object source, CloudEvent cloudEvent, String tenantId, String username) {
        super(source);
        if (tenantId == null) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (username == null) {
            throw new IllegalArgumentException(USERNAME_NULL_ERROR_CODE);
        }
        this.cloudEvent = cloudEvent;
        this.tenantId = tenantId;
        this.username = username;
    }
}
