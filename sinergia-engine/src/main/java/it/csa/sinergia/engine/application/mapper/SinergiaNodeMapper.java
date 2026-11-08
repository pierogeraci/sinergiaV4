package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaNodeDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class SinergiaNodeMapper implements InputObj2DomainObjMapper<SinergiaNodeDTO, SinergiaNode> {
    @Override
    public SinergiaNode inputRequestObj2DomainObj(SinergiaNodeDTO inputRequest) {
        SinergiaNode zoonNode = new SinergiaNode();
        zoonNode.setId(stringToObjectId(inputRequest.getId()));
        zoonNode.setJbpmId(inputRequest.getJbpmId());
        zoonNode.setLabel(new Multilingual(inputRequest.getLabelIT(), inputRequest.getLabelEN()));
        zoonNode.setPolicyId(stringToObjectId(inputRequest.getPolicyId()));
        zoonNode.setPolicyName(inputRequest.getPolicyName());
        zoonNode.setRuleId(stringToObjectId(inputRequest.getRuleId()));
        zoonNode.setRuleName(inputRequest.getRuleName());
        zoonNode.setType(inputRequest.getType());
        zoonNode.setUniqueId(inputRequest.getUniqueId());
        return zoonNode;
    }

    @Override
    public SinergiaNodeDTO domainObj2InputRequestObj(SinergiaNode domainObject) {
        SinergiaNodeDTO zoonNodeDTO = new SinergiaNodeDTO();
        zoonNodeDTO.setId(objectIdToString(domainObject.getId()));
        zoonNodeDTO.setJbpmId(domainObject.getJbpmId());
        zoonNodeDTO.setLabelIT(domainObject.getLabel().getIt());
        zoonNodeDTO.setLabelEN(domainObject.getLabel().getEn());
        zoonNodeDTO.setPolicyId(objectIdToString(domainObject.getPolicyId()));
        zoonNodeDTO.setPolicyName(domainObject.getPolicyName());
        zoonNodeDTO.setRuleId(objectIdToString(domainObject.getRuleId()));
        zoonNodeDTO.setRuleName(domainObject.getRuleName());
        zoonNodeDTO.setType(domainObject.getType());
        zoonNodeDTO.setUniqueId(domainObject.getUniqueId());
        return zoonNodeDTO;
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
