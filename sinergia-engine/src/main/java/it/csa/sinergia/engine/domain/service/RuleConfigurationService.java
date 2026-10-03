package it.csa.sinergia.engine.domain.service;


import it.csa.sinergia.engine.application.inputport.RuleConfigurationUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.RuleConfigurationModel;
import it.csa.sinergia.engine.infrastructure.mapper.RuleConfigurationDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleConfigurationDocument;


import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_RULE_CONFIGURATION_NOT_FOUND_ERROR_CODE;

public class RuleConfigurationService implements RuleConfigurationUseCase {

    private final MongoDbAdapter<RuleConfigurationDocument> mongoDbAdapter;

    private static final String COLLECTION_NAME = "RuleConfigurationDocument";

    private static final String TYPE_FIELD = "codeType";

    private static final String LANGUAGE_FIELD = "language";
    private final RuleConfigurationDocumentMapper ruleConfigurationDocumentMapper;


    public RuleConfigurationService(MongoDbAdapter<RuleConfigurationDocument> mongoDbAdapter, RuleConfigurationDocumentMapper ruleConfigurationDocumentMapper) {
        this.mongoDbAdapter = mongoDbAdapter;
        this.ruleConfigurationDocumentMapper = ruleConfigurationDocumentMapper;
    }

    @Override
    public List<RuleConfigurationModel> findAllRuleConfiguration(String databaseName) {
        List<RuleConfigurationModel> documentList = new ArrayList<>();
        List<RuleConfigurationDocument> documents = mongoDbAdapter.findAll (databaseName, COLLECTION_NAME, RuleConfigurationDocument.class);
        if (documents.isEmpty()) {
            throw new ResourceNotFoundBusinessException("RuleConfigurationDocument list not found with db name: " + databaseName, RESOURCE_RULE_CONFIGURATION_NOT_FOUND_ERROR_CODE);
        }
        for(RuleConfigurationDocument doc: documents){
            documentList.add(ruleConfigurationDocumentMapper.outputObj2DomainObj(doc));
        }
        return documentList;
    }

    @Override
    public List<RuleConfigurationModel> findRuleConfigurationByLanguage(String language, String databaseName) {
        List<RuleConfigurationModel> documentList = new ArrayList<>();
        List<RuleConfigurationDocument> documents = mongoDbAdapter.findDocumentListByFieldEqualsTo(LANGUAGE_FIELD, language, databaseName, COLLECTION_NAME, RuleConfigurationDocument.class);
        if (documents.isEmpty()) {
            throw new ResourceNotFoundBusinessException("RuleConfigDocument not found with language: " + language, RESOURCE_RULE_CONFIGURATION_NOT_FOUND_ERROR_CODE);
        }
        for(RuleConfigurationDocument doc: documents){
            documentList.add(ruleConfigurationDocumentMapper.outputObj2DomainObj(doc));
        }
        return documentList;
    }

    @Override
    public List<String> findRuleTypeListByLanguage(String language, String databaseName) {
        List<String> typeList = new ArrayList<>();
        List<RuleConfigurationDocument> documents = mongoDbAdapter.findDocumentListByFieldEqualsTo(LANGUAGE_FIELD, language, databaseName, COLLECTION_NAME, RuleConfigurationDocument.class);
        if (documents.isEmpty()) {
            throw new ResourceNotFoundBusinessException("RuleConfigDocument not found with language: " + language, RESOURCE_RULE_CONFIGURATION_NOT_FOUND_ERROR_CODE);
        }
        for(RuleConfigurationDocument doc: documents){
            typeList.add(doc.getRuleType());
        }
        return typeList;
    }

    @Override
    public RuleConfigurationModel findRuleConfigurationByLanguageAndType(String language, String type, String databaseName) {
        //Optional<RuleConfigurationDocument> document = mongoDbAdapter.findDocumentByFieldEqualsTo  (LANGUAGE_FIELD, language, databaseName, COLLECTION_NAME, RuleConfigurationDocument.class);

        Optional<RuleConfigurationDocument> document = mongoDbAdapter.findDocumentByMultiFieldEqualsTo("ruleType", type, LANGUAGE_FIELD, language, databaseName, COLLECTION_NAME, RuleConfigurationDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("RuleConfigDocument not found with language: " + language, RESOURCE_RULE_CONFIGURATION_NOT_FOUND_ERROR_CODE);
        }
        return ruleConfigurationDocumentMapper.outputObj2DomainObj(document.get());
    }

    @Override
    public List<String> findLanguages(String tenantId) {
        return null;
    }
}
