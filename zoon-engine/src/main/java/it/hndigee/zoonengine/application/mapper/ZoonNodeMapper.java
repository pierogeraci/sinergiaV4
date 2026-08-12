package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonNode;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonNodeDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class ZoonNodeMapper implements InputObj2DomainObjMapper<ZoonNodeDTO, ZoonNode> {
    @Override
    public ZoonNode inputRequestObj2DomainObj(ZoonNodeDTO inputRequest) {
        ZoonNode zoonNode = new ZoonNode();
        zoonNode.setId(stringToObjectId(inputRequest.getId()));
        zoonNode.setJbpmId(inputRequest.getJbpmId());
        zoonNode.setLabel(new Multilingual(inputRequest.getLabelIT(), inputRequest.getLabelEN()));
        zoonNode.setPolicyId(stringToObjectId(inputRequest.getPolicyId()));
        zoonNode.setPolicyName(inputRequest.getPolicyName());
        zoonNode.setType(inputRequest.getType());
        zoonNode.setUniqueId(inputRequest.getUniqueId());
        return zoonNode;
    }

    @Override
    public ZoonNodeDTO domainObj2InputRequestObj(ZoonNode domainObject) {
        ZoonNodeDTO zoonNodeDTO = new ZoonNodeDTO();
        zoonNodeDTO.setId(objectIdToString(domainObject.getId()));
        zoonNodeDTO.setJbpmId(domainObject.getJbpmId());
        zoonNodeDTO.setLabelIT(domainObject.getLabel().getIt());
        zoonNodeDTO.setLabelEN(domainObject.getLabel().getEn());
        zoonNodeDTO.setPolicyId(objectIdToString(domainObject.getPolicyId()));
        zoonNodeDTO.setPolicyName(domainObject.getPolicyName());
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
