package it.csa.sinergia.engine.application.inputport;


import it.csa.sinergia.engine.domain.model.RuleConfigurationModel;

import java.util.List;

public interface RuleConfigurationUseCase {


    List<RuleConfigurationModel> findAllRuleConfiguration(String databaseName);

    List<RuleConfigurationModel> findRuleConfigurationByLanguage(String language, String databaseName);

    List<String> findRuleTypeListByLanguage(String language, String databaseName);

    RuleConfigurationModel findRuleConfigurationByLanguageAndType(String language, String type, String databaseName);

    List<String> findLanguages(String tenantId);
}
