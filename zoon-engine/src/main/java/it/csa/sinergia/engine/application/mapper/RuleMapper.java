package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.RuleDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class RuleMapper implements InputObj2DomainObjMapper<RuleDTO, Rule> {

    @Override
    public Rule inputRequestObj2DomainObj(RuleDTO inputRequest) {
        Rule rule = new Rule();
        rule.setId(stringToObjectId(inputRequest.getId()));
        rule.setName(inputRequest.getName());
        rule.setDescription(inputRequest.getDescription());
        rule.setCode(inputRequest.getCode());
        rule.setLanguage(inputRequest.getLanguage());
        // FIX (Piero Geraci): usage null in input causava NPE → 500 generico; ora errore
        // applicativo 400 gestito da @ControllerAdvice come da requisiti wiki.
        if (inputRequest.getUsage() == null) {
            throw new IllegalArgumentException("RULE_USAGE_NULL");
        }
        rule.setUsage(Rule.ZoonRuleUsage.valueOf(inputRequest.getUsage().toUpperCase()));
        return rule;
    }

    @Override
    public RuleDTO domainObj2InputRequestObj(Rule domain) {
        RuleDTO dto = new RuleDTO();
        dto.setId(objectIdToString(domain.getId()));
        dto.setName(domain.getName());
        dto.setDescription(domain.getDescription());
        dto.setCode(domain.getCode());
        dto.setLanguage(domain.getLanguage());
        // FIX (Piero Geraci): rule storiche senza usage causavano NPE → 500 su GET /api/rule/
        dto.setUsage(domain.getUsage() != null ? domain.getUsage().name().toLowerCase() : null);
        dto.setCreationDate(domain.getCreationDate());
        dto.setCreationUser(domain.getCreationUser());
        dto.setModificationDate(domain.getModificationDate());
        dto.setModificationUser(domain.getModificationUser());

        return dto;
    }

    private String objectIdToString(ObjectId id) {
        if (id != null) {
            return id.toHexString();
        }
        return null;
    }

    private ObjectId stringToObjectId(String id) {
        if (id != null && !id.isEmpty()) {
            return new ObjectId(id);
        }
        return null;
    }
}
