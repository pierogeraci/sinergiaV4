package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Reference;
import it.hndigee.zoonengine.domain.model.ZoonAce;
import it.hndigee.zoonengine.domain.model.ZoonPolicySourceType;
import it.hndigee.zoonengine.domain.model.ZoonPrincipalType;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonAceDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class ZoonAceMapper implements InputObj2DomainObjMapper<ZoonAceDTO, ZoonAce> {

    @Autowired
    private ZoonJobMapper zoonJobMapper;

    @Override
    public ZoonAce inputRequestObj2DomainObj(ZoonAceDTO inputRequest) {
        ZoonAce zoonAce = new ZoonAce();
        zoonAce.setId(stringToObjectId(inputRequest.getId()));
        zoonAce.setPrincipalType(ZoonPrincipalType.fromValue(inputRequest.getPrincipalType()));
        if (inputRequest.getPrincipalSourceType() == null && zoonAce.getPrincipalType().equals(ZoonPrincipalType.EVERYONE)) {
            zoonAce.setPrincipalSourceType(ZoonPolicySourceType.NULL);
        } else if (inputRequest.getPrincipalSourceType() == null) {
            throw new IllegalArgumentException("PrincipalSourceType is required when PrincipalType is not " + ZoonPrincipalType.EVERYONE.getLabel());
        } else {
            zoonAce.setPrincipalSourceType(ZoonPolicySourceType.fromValue(inputRequest.getPrincipalSourceType()));
        }
        zoonAce.setPrincipal(new Reference(stringToObjectId(inputRequest.getPrincipalValueId()), inputRequest.getPrincipalValueName(), null, null, null));
        if (inputRequest.getJobs() != null) {
            zoonAce.setJobs(inputRequest.getJobs().stream().map(zoonJobMapper::inputRequestObj2DomainObj).toList());
        } else {
            zoonAce.setJobs(new ArrayList<>(0));
        }
        return zoonAce;
    }

    @Override
    public ZoonAceDTO domainObj2InputRequestObj(ZoonAce domainObject) {
        ZoonAceDTO zoonAceDTO = new ZoonAceDTO();
        zoonAceDTO.setId(objectIdToString(domainObject.getId()));
        zoonAceDTO.setPrincipalType(domainObject.getPrincipalType().getLabel());
        zoonAceDTO.setPrincipalSourceType(domainObject.getPrincipalSourceType().getLabel());
        if (domainObject.getPrincipal() != null) {
            zoonAceDTO.setPrincipalValueId(domainObject.getPrincipal().getId().toHexString());
            zoonAceDTO.setPrincipalValueName(domainObject.getPrincipal().getName());
        }
        if (domainObject.getJobs() != null) {
            zoonAceDTO.setJobs(domainObject.getJobs().stream().map(zoonJobMapper::domainObj2InputRequestObj).toList());
        } else {
            zoonAceDTO.setJobs(new ArrayList<>(0));
        }
        return zoonAceDTO;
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
