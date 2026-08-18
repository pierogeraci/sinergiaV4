package it.hndigee.zoonengine.infrastructure.workflow;

import it.hndigee.zoonengine.domain.service.ZoonWorkflowManagerConfigService;
import it.hndigee.zoonengine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kie.server.api.marshalling.MarshallingFormat;
import org.kie.server.client.KieServicesClient;
import org.kie.server.client.KieServicesConfiguration;
import org.kie.server.client.KieServicesFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.NO_KIE_CONFIG_FOR_TENANT_ERROR_CODE;
import static it.hndigee.zoonengine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

@Component
@RequiredArgsConstructor
@Slf4j
public class KieServicesClientFactory {

    private final ZoonWorkflowManagerConfigService workflowConfigService;

    // Cache: tenantId -> KieServicesClient (thread-safe)
    private final ConcurrentMap<String, KieServicesClient> clientCache = new ConcurrentHashMap<>();

    /**
     * Fallback tenantId for the KIE Server configuration.
     * The seed changeset (KieServerTenantConfig) stores the config with tenantId="ZoonEngine"
     * regardless of the actual Keycloak realm. In AUTH_MODE=local the JWT realm claim is
     * "master" (default), so a direct lookup would miss the document. We therefore try the
     * caller's tenantId first (supports future multi-tenant KIE configs) and fall back to the
     * legacy "ZoonEngine" key when nothing is found.
     */
    private static final String FALLBACK_KIE_TENANT_ID = "ZoonEngine";

    public KieServicesClient getClientForTenant(String tenantId) {
        return clientCache.computeIfAbsent(tenantId, id -> {
            JbpmServerConfigDocument config = workflowConfigService
                    .findKieServerConfigByTenantId(tenantId, MASTER_DB_NAME)
                    .or(() -> {
                        log.warn("Nessuna KIE config per tenant '{}', fallback su '{}'", tenantId, FALLBACK_KIE_TENANT_ID);
                        return workflowConfigService.findKieServerConfigByTenantId(FALLBACK_KIE_TENANT_ID, MASTER_DB_NAME);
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