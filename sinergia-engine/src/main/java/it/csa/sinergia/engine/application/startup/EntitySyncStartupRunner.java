package it.csa.sinergia.engine.application.startup;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.utils.ConstEvent;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;

/**
 * Riesegue automaticamente il sync di tutte le entità engine-native verso zoon-entity
 * ad ogni riavvio di zoon-engine. Questo evita che le correzioni al codice di sync
 * richiedano un trigger manuale via curl dopo ogni restart.
 *
 * Gira in un thread separato per non bloccare l'avvio del servizio.
 * Esegue fino a MAX_RETRY tentativi, attendendo RETRY_DELAY_MS tra l'uno e l'altro,
 * per dare tempo a zoon-entity di essere disponibile.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EntitySyncStartupRunner {

    private static final int MAX_RETRY = 10;
    private static final long RETRY_DELAY_MS = 6_000L;

    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final RestTemplateService restTemplateService;
    private final ConstEvent constEvent;

    @Value("${KEYCLOAK_REALM:master}")
    private String tenantId;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        Thread syncThread = new Thread(this::syncAllEntities, "entity-sync-startup");
        syncThread.setDaemon(true);
        syncThread.start();
    }

    private void syncAllEntities() {
        log.info("EntitySyncStartupRunner: avvio sync automatico entità engine-native (tenant={}).", tenantId);

        List<SinergiaEntity> entities = loadEntitiesWithRetry();
        if (entities == null || entities.isEmpty()) {
            log.info("EntitySyncStartupRunner: nessuna entità engine-native trovata su MongoDB. Sync non necessario.");
            return;
        }

        log.info("EntitySyncStartupRunner: trovate {} entità da sincronizzare.", entities.size());
        int successCount = 0;
        int failCount = 0;

        for (SinergiaEntity entity : entities) {
            try {
                syncEntity(entity);
                successCount++;
                log.info("EntitySyncStartupRunner: sync OK per '{}'.", entity.getEntityName());
            } catch (Exception e) {
                failCount++;
                log.warn("EntitySyncStartupRunner: sync fallito per '{}': {}.", entity.getEntityName(), e.getMessage());
            }
        }

        log.info("EntitySyncStartupRunner: sync completato. Successi={}, Fallimenti={}.", successCount, failCount);
    }

    /**
     * Carica le entità da MongoDB con retry, attendendo che zoon-entity sia disponibile.
     */
    private List<SinergiaEntity> loadEntitiesWithRetry() {
        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            try {
                List<SinergiaEntity> entities = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
                log.info("EntitySyncStartupRunner: caricamento entità riuscito al tentativo {}.", attempt);
                return entities != null ? entities : new ArrayList<>();
            } catch (Exception e) {
                log.warn("EntitySyncStartupRunner: tentativo {}/{} fallito ({}). Attendo {}ms...",
                        attempt, MAX_RETRY, e.getMessage(), RETRY_DELAY_MS);
                if (attempt < MAX_RETRY) {
                    sleep(RETRY_DELAY_MS);
                }
            }
        }
        log.error("EntitySyncStartupRunner: impossibile caricare le entità dopo {} tentativi. Sync annullato.", MAX_RETRY);
        return new ArrayList<>();
    }

    /**
     * Invia il payload di sync per una singola entità a zoon-entity,
     * con lo stesso formato usato da SinergiaEntityListener per gli eventi CREATED/UPDATED.
     */
    private void syncEntity(SinergiaEntity entity) {
        Map<String, Object> body = new HashMap<>();
        body.put(ENTITY_ID, entity.getId().toHexString());
        body.put(ENTITY_TYPE, entity.getEntityName());
        body.put("creatable", entity.isCreatable());
        body.put("sinergiaFolder", entity.isSinergiaFolder());
        body.put("properties", buildPropertiesPayload(entity));
        body.put("assets", buildAssetsPayload(entity));

        Map<String, String> headers = new HashMap<>();
        headers.put(ID_ORGANIZATION, tenantId);

        restTemplateService.put(constEvent.getUrlEntitySinergiaEntity(), headers, body, Object.class);
    }

    /**
     * Costruisce il payload delle proprietà dell'entità.
     * Logica analoga a SinergiaEntityListener.buildPropertiesPayload.
     */
    private List<Map<String, Object>> buildPropertiesPayload(SinergiaEntity entity) {
        List<Map<String, Object>> propertyList = new ArrayList<>();
        if (entity.getProperties() == null) {
            return propertyList;
        }
        for (SinergiaProperty property : entity.getProperties()) {
            if (property == null || property.getStructuredId() != null) {
                continue;
            }
            Map<String, Object> propertyMap = new HashMap<>();
            propertyMap.put("name", property.getPropertyName());
            propertyMap.put("labelIt", property.getLabel() != null && property.getLabel().getIt() != null
                    ? property.getLabel().getIt() : property.getPropertyName());
            propertyMap.put("labelEn", property.getLabel() != null && property.getLabel().getEn() != null
                    ? property.getLabel().getEn() : property.getPropertyName());
            propertyMap.put("placeholderIt", property.getPlaceholder() != null && property.getPlaceholder().getIt() != null
                    ? property.getPlaceholder().getIt() : "");
            propertyMap.put("placeholderEn", property.getPlaceholder() != null && property.getPlaceholder().getEn() != null
                    ? property.getPlaceholder().getEn() : "");
            propertyMap.put("type", property.getType() != null ? property.getType().name().toLowerCase() : "string");
            propertyMap.put("widget", property.getWidget() != null ? property.getWidget().name().toLowerCase() : "textbox");
            propertyMap.put("validator", property.getValidator());
            propertyMap.put("option", property.getOption() == null ? "none" : property.getOption().name().toLowerCase());
            propertyMap.put("stringValue", property.getStringValue());
            propertyMap.put("datePattern", property.getDatePattern());
            propertyMap.put("searchable", property.isSearchable());
            propertyMap.put("tableColumn", property.isTableColumn());
            propertyMap.put("sortable", property.isSortable());
            propertyMap.put("multiple", Boolean.TRUE.equals(property.getMultiple()));
            propertyList.add(propertyMap);
        }
        return propertyList;
    }

    /**
     * The legacy configuration endpoints are not available for Engine-native entities.
     * Send their embedded resources explicitly so zoon-entity can build the form
     * component together with the regular property components.
     */
    private List<Map<String, Object>> buildAssetsPayload(SinergiaEntity entity) {
        List<Map<String, Object>> assetList = new ArrayList<>();
        if (entity.getContents() == null) {
            return assetList;
        }
        for (SinergiaContent content : entity.getContents()) {
            // Referenced contents are separate items in the folder hierarchy, not embedded files.
            if (content == null || Boolean.TRUE.equals(content.getByReference())
                    || content.getContent() == null || content.getContent().getName() == null) {
                continue;
            }
            Map<String, Object> assetMap = new HashMap<>();
            assetMap.put("name", content.getContent().getName());
            assetMap.put("labelIt", content.getLabel() != null && content.getLabel().getIt() != null
                    ? content.getLabel().getIt() : content.getContent().getLabelIT());
            assetMap.put("labelEn", content.getLabel() != null && content.getLabel().getEn() != null
                    ? content.getLabel().getEn() : content.getContent().getLabelEN());
            assetMap.put("multiple", Boolean.TRUE.equals(content.getMultiple()));
            assetList.add(assetMap);
        }
        return assetList;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
