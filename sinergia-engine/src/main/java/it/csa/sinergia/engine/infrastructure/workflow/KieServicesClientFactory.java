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
import org.springframework.beans.factory.annotation.Value;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.NO_KIE_CONFIG_FOR_TENANT_ERROR_CODE;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

@Component
@RequiredArgsConstructor
@Slf4j
public class KieServicesClientFactory {

    private final SinergiaWorkflowManagerConfigService workflowConfigService;

    @Value("${sinergia.engine.config.workflow.http-timeout-ms:60000}")
    private long requestTimeoutMs = 60_000L;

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


    public KieServicesClient getClientForTenant(String tenantId) {
        return clientCache.computeIfAbsent(tenantId, id -> {
            // The technical database is not a tenant. Never borrow another tenant's credentials.
            JbpmServerConfigDocument config = workflowConfigService
                    .findKieServerConfigByTenantId(tenantId, MASTER_DB_NAME)
                    .orElseThrow(() -> new IllegalArgumentException(NO_KIE_CONFIG_FOR_TENANT_ERROR_CODE + " " + tenantId));

            KieServicesConfiguration conf = KieServicesFactory.newRestConfiguration(
                    config.getUrl(), config.getUsername(), config.getPassword());
            conf.setMarshallingFormat(MarshallingFormat.JSON);
            // Il default KIE (5s) può scadere durante la compilazione del KJAR: il container
            // nasce comunque e il client esclude l'endpoint, mascherando il timeout come NoEndpoint.
            conf.setTimeout(requestTimeoutMs);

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