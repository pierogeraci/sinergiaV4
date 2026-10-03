package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPolicyDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaPolicyMapper implements InputObj2DomainObjMapper<SinergiaPolicyDTO, SinergiaPolicy> {

    @Autowired
    private SinergiaAceMapper zoonAceMapper;

    @Override
    public SinergiaPolicy inputRequestObj2DomainObj(SinergiaPolicyDTO inputRequest) {
        SinergiaPolicy zoonPolicy = new SinergiaPolicy();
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
    public SinergiaPolicyDTO domainObj2InputRequestObj(SinergiaPolicy domainObject) {
        SinergiaPolicyDTO zoonPolicyDTO = new SinergiaPolicyDTO();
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
