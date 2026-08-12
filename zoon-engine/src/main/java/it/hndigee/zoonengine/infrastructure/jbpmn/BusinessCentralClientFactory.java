package it.hndigee.zoonengine.infrastructure.jbpmn;

import it.hndigee.zoonengine.domain.service.ZoonWorkflowManagerConfigService;
import it.hndigee.zoonengine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.NO_BUSINESS_CENTRAL_CONFIG_FOR_TENANT_ERROR_CODE;
import static it.hndigee.zoonengine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

@Component
@RequiredArgsConstructor
public class BusinessCentralClientFactory {

    private final ZoonWorkflowManagerConfigService adapter;

    // Cache: tenantId -> KieServicesClient (thread-safe)
    private final ConcurrentMap<String, JbpmServerConfigDocument> clientCache = new ConcurrentHashMap<>();

    public JbpmServerConfigDocument getClientForTenant(String tenantId) {

        return clientCache.computeIfAbsent(tenantId, id -> {
            Optional<JbpmServerConfigDocument> businessCentralConfig = adapter.findBusinessCentralConfigByTenantId(id, MASTER_DB_NAME);
            return businessCentralConfig.orElseThrow(() -> new IllegalArgumentException(NO_BUSINESS_CENTRAL_CONFIG_FOR_TENANT_ERROR_CODE));
        });
    }
}