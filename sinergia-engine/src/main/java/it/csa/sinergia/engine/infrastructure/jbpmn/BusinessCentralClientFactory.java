package it.csa.sinergia.engine.infrastructure.jbpmn;

import it.csa.sinergia.engine.domain.service.SinergiaWorkflowManagerConfigService;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.NO_BUSINESS_CENTRAL_CONFIG_FOR_TENANT_ERROR_CODE;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

@Component
@RequiredArgsConstructor
public class BusinessCentralClientFactory {

    private final SinergiaWorkflowManagerConfigService adapter;

    // Cache: tenantId -> KieServicesClient (thread-safe)
    private final ConcurrentMap<String, JbpmServerConfigDocument> clientCache = new ConcurrentHashMap<>();

    public JbpmServerConfigDocument getClientForTenant(String tenantId) {

        return clientCache.computeIfAbsent(tenantId, id -> {
            Optional<JbpmServerConfigDocument> businessCentralConfig = adapter.findBusinessCentralConfigByTenantId(id, MASTER_DB_NAME);
            return businessCentralConfig.orElseThrow(() -> new IllegalArgumentException(NO_BUSINESS_CENTRAL_CONFIG_FOR_TENANT_ERROR_CODE));
        });
    }
}