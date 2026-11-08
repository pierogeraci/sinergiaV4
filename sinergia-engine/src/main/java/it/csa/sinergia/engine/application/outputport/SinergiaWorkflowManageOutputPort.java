package it.csa.sinergia.engine.application.outputport;


import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;

import java.util.Optional;

public interface SinergiaWorkflowManageOutputPort {

    public Optional<JbpmServerConfigDocument> findKieServerConfigByTenantId(String tenantId, String databaseName);
    public Optional<JbpmServerConfigDocument> findBusinessCentralConfigByTenantId (String tenantId, String databaseName);

}
