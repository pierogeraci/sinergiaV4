package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RuleDocument;
import org.springframework.stereotype.Component;

@Component
public class RuleDocumentMapper implements DomainObj2OutputObjMapper<Rule, RuleDocument> {

    @Override
    public RuleDocument domainObj2OutputObject(Rule domain) {
        RuleDocument document = new RuleDocument();
        document.setId(domain.getId());
        document.setName(domain.getName());
        document.setDescription(domain.getDescription());
        document.setCode(domain.getCode());
        document.setLanguage(domain.getLanguage());
        document.setUsage(domain.getUsage().name().toLowerCase());
        document.setCreationDate(domain.getCreationDate());
        document.setModificationDate(domain.getModificationDate());
        return document;
    }

    @Override
    public Rule outputObj2DomainObj(RuleDocument document) {
        Rule domain = new Rule();
        domain.setId(document.getId());
        domain.setName(document.getName());
        domain.setDescription(document.getDescription());
        domain.setCode(document.getCode());
        domain.setLanguage(document.getLanguage());
        domain.setUsage(Rule.ZoonRuleUsage.valueOf(document.getUsage().toUpperCase()));
        domain.setCreationDate(document.getCreationDate());
        domain.setModificationDate(document.getModificationDate());
        return domain;
    }
}
