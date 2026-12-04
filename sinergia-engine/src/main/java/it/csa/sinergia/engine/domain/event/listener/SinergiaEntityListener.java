package it.csa.sinergia.engine.domain.event.listener;


import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.cloudevents.CloudEvent;
import io.cloudevents.CloudEventData;
import it.csa.sinergia.engine.application.outputport.EventStoreOutputPort;
import it.csa.sinergia.engine.application.outputport.SinergiaAsyncEventListener;
import it.csa.sinergia.engine.domain.event.RegisterSinergiaEntityEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.utils.ConstEvent;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstEvent.*;


@Slf4j
@RequiredArgsConstructor
public class SinergiaEntityListener implements SinergiaAsyncEventListener<RegisterSinergiaEntityEvent> {

    private final RestTemplateService restTemplateService;
    private final EventStoreOutputPort eventStoreAdapter;
    private final ConstEvent constEvent;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase entityUseCase;

    @Override
    public void onAsyncApplicationEvent(RegisterSinergiaEntityEvent event) {
        String tenantId = event.getTenantId();
        CloudEvent cloudEvent = event.getCloudEvent();

        try {
            String eventType = cloudEvent.getType();
            CloudEventData data = cloudEvent.getData();
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            objectMapper.registerModule(new com.fasterxml.jackson.datatype.jdk8.Jdk8Module());
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            // I dati del CloudEvent sono serializzati come byte JSON (vedi SinergiaEvent):
            // il cast a JsonParser fallirebbe sempre con ClassCastException a runtime.
            com.fasterxml.jackson.databind.JsonNode eventData = objectMapper.readTree(data.toBytes());
            SinergiaEntity sinergiaEntity = objectMapper.treeToValue(eventData, SinergiaEntity.class);
            if (eventData.hasNonNull("syncEntityId")) {
                sinergiaEntity.setId(new ObjectId(eventData.get("syncEntityId").asText()));
            }
            switch (eventType) {
                case ZOON_ENTITY_CREATED, ZOON_ENTITY_UPDATED -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put(ENTITY_ID, sinergiaEntity.getId().toHexString());
                    body.put(ENTITY_TYPE, sinergiaEntity.getEntityName());
                    body.put("creatable", sinergiaEntity.isCreatable());
                    if (sinergiaEntity.getLabelSingle() != null) {
                        Map<String, String> labelSingle = new HashMap<>();
                        labelSingle.put("it", sinergiaEntity.getLabelSingle().getIt());
                        labelSingle.put("en", sinergiaEntity.getLabelSingle().getEn());
                        body.put("labelSingle", labelSingle);
                    }
                    if (sinergiaEntity.getLabelMulti() != null) {
                        Map<String, String> labelMulti = new HashMap<>();
                        labelMulti.put("it", sinergiaEntity.getLabelMulti().getIt());
                        labelMulti.put("en", sinergiaEntity.getLabelMulti().getEn());
                        body.put("labelMulti", labelMulti);
                    }
                    // Gerarchia a cartelle (Fase 8): il Client instrada le entità cartella verso
                    // una pagina dedicata invece della lista standard.
                    body.put("sinergiaFolder", sinergiaEntity.isSinergiaFolder());
                    // "" = nessuna scelta: cancella anche un valore già sincronizzato. Dal documento
                    // persistito, dove la scelta ereditata alla creazione è già risolta.
                    SinergiaEntity openSource = entityUseCase == null
                            ? sinergiaEntity : entityUseCase.findById(sinergiaEntity.getId(), tenantId);
                    body.put("openPropertyName", openSource.getOpenPropertyName() == null ? "" : openSource.getOpenPropertyName());
                    // Dal documento persistito (già normalizzato); lista vuota = ordine naturale.
                    body.put("tableColumnOrder", openSource.getTableColumnOrder() == null
                            ? new java.util.ArrayList<String>() : new java.util.ArrayList<>(openSource.getTableColumnOrder()));
                    // Invia anche le definizioni delle proprietà: servono a zoon-entity per
                    // costruire fieldset e componenti della form (le entità engine-native
                    // non esistono nel JCR, quindi mapEntity non può recuperarle da lì).
                    // Resolve persisted reference IDs, not Jackson's lossy nested ObjectId snapshots.
                    SinergiaEntity persisted = entityUseCase == null
                            ? sinergiaEntity : entityUseCase.findById(sinergiaEntity.getId(), tenantId);
                    body.put("properties", entityUseCase == null
                            ? it.csa.sinergia.engine.domain.utils.EntityFormPayload.buildForSync(sinergiaEntity, reference -> reference.getName())
                            : it.csa.sinergia.engine.domain.utils.EntityFormPayload.buildForSync(
                                    persisted,
                                    ref -> entityUseCase.findByIdNotDeleted(ref.getId(), tenantId).getEntityName()));
                    // Layout effettivo della form (associato, altrimenti il primo, altrimenti nessuno):
                    // stessa regola del runner di sincronizzazione all'avvio.
                    body.put("layout", it.csa.sinergia.engine.domain.utils.EntityFormPayload.buildLayout(persisted));
                    body.put("assets", buildAssetsPayload(sinergiaEntity, tenantId));
                    Map<String, String> header = new HashMap<>();
                    header.put(ID_ORGANIZATION, tenantId);
                    restTemplateService.put(constEvent.getUrlEntitySinergiaEntity(), header, body, Object.class);
                }
                case ZOON_ENTITY_DELETED -> {
                    Map<String, String> header = new HashMap<>();
                    header.put(ENTITY_ID, sinergiaEntity.getId().toString());
                    header.put(ENTITY_TYPE, sinergiaEntity.getEntityName());
                    header.put(ID_ORGANIZATION, tenantId);
                    restTemplateService.delete(constEvent.getUrlEntitySinergiaEntity(), header);
                }
                default ->
                        throw new BusinessRuleViolationException("Invalid Event Type", BUSINESS_RULE_VIOLATION_INVALID_EVENT_TYPE_ERROR_CODE);
            }

            eventStoreAdapter.updateEventAsProcessed(cloudEvent.getId(), tenantId);


        } catch (Exception e) {
            log.error("Error procesando RegisterSinergiaEntityEvent: {}", e.getMessage(), e);
            String errorMessage = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            errorMessage = errorMessage.replaceAll("[\\r\\n]+", " ");
            if (errorMessage.length() > 300) {
                errorMessage = errorMessage.substring(0, 300);
            }
            eventStoreAdapter.updateEventAsInError(cloudEvent.getId(), tenantId, errorMessage);
            throw new TechnicalException("Error procesando RegisterSinergiaEntityEvent", TECHNICAL_ERROR_FAILED_CALLING_MICROSERVICE_ERROR_CODE, e);
        }
    }

    private List<Map<String, Object>> buildAssetsPayload(SinergiaEntity sinergiaEntity, String tenantId) {
        return it.csa.sinergia.engine.domain.utils.EntityFormPayload.buildAssets(sinergiaEntity,
                name -> resolveContained(name, tenantId));
    }

    /** Ultima versione dell'entità contenuta (qualunque stato), null se non risolvibile. */
    private SinergiaEntity resolveContained(String name, String tenantId) {
        if (entityUseCase == null) return null;
        try {
            return entityUseCase.findByNameLastVersionAnyStatus(name, tenantId);
        } catch (Exception e) {
            log.warn("Sync form: entità contenuta '{}' non risolvibile: {}", name, e.getMessage());
            return null;
        }
    }
}
