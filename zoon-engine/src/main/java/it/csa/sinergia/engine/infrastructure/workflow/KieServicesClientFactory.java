package it.csa.sinergia.engine.infrastructure.workflow;

import it.csa.sinergia.engine.domain.service.SinergiaWorkflowManagerConfigService;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kie.server.api.marshalling.MarshallingFormat;
import org.kie.server.client.KieServicesClient;
import org.kie.server.client.KieServicesConfiguration;
import org.kie.server.client.KieServicesFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.NO_KIE_CONFIG_FOR_TENANT_ERROR_CODE;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

@Component
@RequiredArgsConstructor
@Slf4j
public class KieServicesClientFactory {

    private final SinergiaWorkflowManagerConfigService workflowConfigService;

    // Cache: tenantId -> KieServicesClient (thread-safe)
    private final ConcurrentMap<String, KieServicesClient> clientCache = new ConcurrentHashMap<>();


    /**
     * Invalida la cache dei client KIE per tutti i tenant, forzando la riconnessione
     * al prossimo utilizzo. Utile dopo il deploy di nuovi container su KIE Server.
     */
    public void clearCache() {
        log.info("KieServicesClientFactory: invalidazione cache client KIE ({} tenant rimossi)", clientCache.size());
        clientCache.clear();
    }


    private static final String DEFAULT_KIE_TENANT_ID = "SinergiaEngine";

    public KieServicesClient getClientForTenant(String tenantId) {
        return clientCache.computeIfAbsent(tenantId, id -> {
            // Try the exact tenant first; fall back to the global "SinergiaEngine" seed config
            // (needed in local AUTH_MODE where JWT realm = "master" but MongoDB has tenantId = "SinergiaEngine")
            JbpmServerConfigDocument config = workflowConfigService
                    .findKieServerConfigByTenantId(tenantId, MASTER_DB_NAME)
                    .or(() -> {
                        log.warn("KIE config non trovata per tenant '{}', fallback su '{}'", tenantId, DEFAULT_KIE_TENANT_ID);
                        return workflowConfigService.findKieServerConfigByTenantId(DEFAULT_KIE_TENANT_ID, MASTER_DB_NAME);
                    })
                    .orElseThrow(() -> new IllegalArgumentException(NO_KIE_CONFIG_FOR_TENANT_ERROR_CODE + " " + tenantId));

            KieServicesConfiguration conf = KieServicesFactory.newRestConfiguration(
                    config.getUrl(), config.getUsername(), config.getPassword());
            conf.setMarshallingFormat(MarshallingFormat.JSON);

            // LOG 1 – cosa vede la configuration
            log.info("KIE config for tenant {}: url={}, conf.capabilities={}",
                    tenantId, config.getUrl(), conf.getCapabilities());

            KieServicesClient client = KieServicesFactory.newKieServicesClient(conf);

            // LOG 2 – cosa dice il server *visto dal client*
            try {
                var info = client.getServerInfo().getResult();
                log.info("KIE serverInfo for tenant {}: id={}, version={}, capabilities={}",
                        tenantId, info.getServerId(), info.getVersion(), info.getCapabilities());
            } catch (Exception e) {
                log.error("Unable to read serverInfo for tenant {}: {}", tenantId, e.getMessage(), e);
            }

            return client;
        });
    }
}