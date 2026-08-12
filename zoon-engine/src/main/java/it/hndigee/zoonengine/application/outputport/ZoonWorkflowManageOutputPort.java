package it.hndigee.zoonengine.application.outputport;


import it.hndigee.zoonengine.infrastructure.persistence.entity.JbpmServerConfigDocument;

import java.util.Optional;

public interface ZoonWorkflowManageOutputPort {

    public Optional<JbpmServerConfigDocument> findKieServerConfigByTenantId(String tenantId, String databaseName);
    public Optional<JbpmServerConfigDocument> findBusinessCentralConfigByTenantId (String tenantId, String databaseName);

}
