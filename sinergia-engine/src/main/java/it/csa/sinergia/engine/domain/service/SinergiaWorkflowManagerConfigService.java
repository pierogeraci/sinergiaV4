package it.csa.sinergia.engine.domain.service;


import it.csa.sinergia.engine.application.outputport.SinergiaWorkflowManageOutputPort;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;


import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.TECHNICAL_ERROR_FINDING_KIE_SERVER_CONFIG_ERROR_CODE;


@Slf4j
@Component
public class SinergiaWorkflowManagerConfigService implements SinergiaWorkflowManageOutputPort {

    private final MongoDbAdapter<JbpmServerConfigDocument> mongoDbAdapter;

    private static final String KIE_SERVER_COLLECTION_NAME = "KieServerConfig";
    private static final String BUSINESS_CENTRAL_COLLECTION_NAME = "BusinessCentralServerConfig";
    private static final String TENANT_ID_FIELD = "tenantId";

    public SinergiaWorkflowManagerConfigService(MongoDbAdapter<JbpmServerConfigDocument> mongoDbAdapter) {
        this.mongoDbAdapter = mongoDbAdapter;
    }

    @Override
    public Optional<JbpmServerConfigDocument> findKieServerConfigByTenantId(String tenantId, String databaseName) {

        try {
            Optional<JbpmServerConfigDocument> kieServerConfig = mongoDbAdapter.findDocumentByFieldEqualsTo(TENANT_ID_FIELD, tenantId, databaseName, KIE_SERVER_COLLECTION_NAME, JbpmServerConfigDocument.class);
            return kieServerConfig.map(document -> (JbpmServerConfigDocument) document);
        } catch (Exception e) {
            throw new TechnicalException("Technical error while finding event by ID: " + e.getMessage(), TECHNICAL_ERROR_FINDING_KIE_SERVER_CONFIG_ERROR_CODE, e);
        }
    }

    @Override
    public Optional<JbpmServerConfigDocument> findBusinessCentralConfigByTenantId(String tenantId, String databaseName) {

        try {
            Optional<JbpmServerConfigDocument> kieServerConfig = mongoDbAdapter.findDocumentByFieldEqualsTo(TENANT_ID_FIELD, tenantId, databaseName, BUSINESS_CENTRAL_COLLECTION_NAME, JbpmServerConfigDocument.class);
            return kieServerConfig.map(document -> document);
        } catch (Exception e) {
            throw new TechnicalException("Technical error while finding event by ID: " + e.getMessage(), TECHNICAL_ERROR_FINDING_KIE_SERVER_CONFIG_ERROR_CODE, e);
        }
    }



}
