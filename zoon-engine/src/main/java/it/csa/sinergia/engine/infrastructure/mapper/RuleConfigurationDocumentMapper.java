package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.RuleConfigurationModel;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleConfigurationDocument;
import org.springframework.stereotype.Component;


@Component
public class RuleConfigurationDocumentMapper implements DomainObj2OutputObjMapper<RuleConfigurationModel, RuleConfigurationDocument> {

    @Override
    public RuleConfigurationDocument domainObj2OutputObject(RuleConfigurationModel dto) {

        if (dto == null) {
            return null;
        }

        RuleConfigurationDocument document = new RuleConfigurationDocument();
        document.setId(dto.getId());
        document.setLanguage(dto.getLanguage());
        document.setRuleType(dto.getRuleType());
        document.setRuleCode(dto.getRuleCode());
        return document;
    }

    @Override
    public RuleConfigurationModel outputObj2DomainObj(RuleConfigurationDocument document) {

        if (document == null) {
            return null;
        }
        RuleConfigurationModel dto = new RuleConfigurationModel();
        dto.setId(document.getId());
        dto.setLanguage(document.getLanguage());
        dto.setRuleType(document.getRuleType());
        dto.setRuleCode(document.getRuleCode());
        return dto;
    }
}
