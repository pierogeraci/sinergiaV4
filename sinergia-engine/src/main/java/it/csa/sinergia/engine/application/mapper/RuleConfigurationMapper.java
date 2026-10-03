package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.RuleConfigurationModel;
import it.csa.sinergia.engine.infrastructure.rest.data.response.config.RuleConfigurationResponseDto;
import org.springframework.stereotype.Component;

@Component
public class RuleConfigurationMapper implements InputObj2DomainObjMapper<RuleConfigurationResponseDto, RuleConfigurationModel> {

    @Override
    public RuleConfigurationModel inputRequestObj2DomainObj(RuleConfigurationResponseDto inputRequest) {

        RuleConfigurationModel ruleConfigurationMapper = new RuleConfigurationModel();
        ruleConfigurationMapper.setLanguage(inputRequest.getLanguage());
        ruleConfigurationMapper.setRuleCode(inputRequest.getRuleCode());
        ruleConfigurationMapper.setRuleType(inputRequest.getRuleType());

        return ruleConfigurationMapper;
    }

    @Override
    public RuleConfigurationResponseDto domainObj2InputRequestObj(RuleConfigurationModel domainObject) {

        RuleConfigurationResponseDto ruleConfigurationResponseDto = new RuleConfigurationResponseDto();
        ruleConfigurationResponseDto.setLanguage(domainObject.getLanguage());
        ruleConfigurationResponseDto.setRuleCode(domainObject.getRuleCode());
        ruleConfigurationResponseDto.setRuleType(domainObject.getRuleType());

        return ruleConfigurationResponseDto;
    }

}
