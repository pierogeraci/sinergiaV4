package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.ZoonPolicy;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonPolicyDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonPolicyMapper implements InputObj2DomainObjMapper<ZoonPolicyDTO, ZoonPolicy> {

    @Autowired
    private ZoonAceMapper zoonAceMapper;

    @Override
    public ZoonPolicy inputRequestObj2DomainObj(ZoonPolicyDTO inputRequest) {
        ZoonPolicy zoonPolicy = new ZoonPolicy();
        zoonPolicy.setId(stringToObjectId(inputRequest.getId()));
        zoonPolicy.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        zoonPolicy.setName(inputRequest.getName());
        zoonPolicy.setLabel(inputRequest.getLabel());
        zoonPolicy.setCreationDate(inputRequest.getCreationDate());
        zoonPolicy.setModificationDate(inputRequest.getModificationDate());
        zoonPolicy.setCreationUser(inputRequest.getCreationUser());
        zoonPolicy.setModificationUser(inputRequest.getModificationUser());

        if (inputRequest.getAces() != null) {
            zoonPolicy.setAces(inputRequest.getAces().stream()
                    .map(zoonAceMapper::inputRequestObj2DomainObj)
                    .toList());
        }
        else {
            zoonPolicy.setAces(new java.util.ArrayList<>(0));
        }
        return zoonPolicy;
    }

    @Override
    public ZoonPolicyDTO domainObj2InputRequestObj(ZoonPolicy domainObject) {
        ZoonPolicyDTO zoonPolicyDTO = new ZoonPolicyDTO();
        zoonPolicyDTO.setId(objectIdToString(domainObject.getId()));
        zoonPolicyDTO.setEntityId(objectIdToString(domainObject.getEntityId()));
        zoonPolicyDTO.setName(domainObject.getName());
        zoonPolicyDTO.setLabel(domainObject.getLabel());
        zoonPolicyDTO.setCreationDate(domainObject.getCreationDate());
        zoonPolicyDTO.setModificationDate(domainObject.getModificationDate());
        zoonPolicyDTO.setCreationUser(domainObject.getCreationUser());
        zoonPolicyDTO.setModificationUser(domainObject.getModificationUser());

        if (domainObject.getAces() != null) {
            zoonPolicyDTO.setAces(domainObject.getAces().stream()
                    .map(zoonAceMapper::domainObj2InputRequestObj)
                    .toList());
        }
        else {
            zoonPolicyDTO.setAces(new java.util.ArrayList<>(0));
        }
        return zoonPolicyDTO;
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
