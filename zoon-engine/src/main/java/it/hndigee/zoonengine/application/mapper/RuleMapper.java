package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Rule;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.RuleDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class RuleMapper implements InputObj2DomainObjMapper<RuleDTO, Rule> {

    @Override
    public Rule inputRequestObj2DomainObj(RuleDTO inputRequest) {
        Rule rule = new Rule();
        rule.setId(stringToObjectId(inputRequest.getId()));
        rule.setName(inputRequest.getName());
        rule.setCode(inputRequest.getCode());
        rule.setLanguage(inputRequest.getLanguage());
        rule.setUsage(Rule.ZoonRuleUsage.valueOf(inputRequest.getUsage().toUpperCase()));
        return rule;
    }

    @Override
    public RuleDTO domainObj2InputRequestObj(Rule domain) {
        RuleDTO dto = new RuleDTO();
        dto.setId(objectIdToString(domain.getId()));
        dto.setName(domain.getName());
        dto.setCode(domain.getCode());
        dto.setLanguage(domain.getLanguage());
        dto.setUsage(domain.getUsage().name().toLowerCase());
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
