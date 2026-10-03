package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaAce;
import it.csa.sinergia.engine.domain.model.SinergiaPolicySourceType;
import it.csa.sinergia.engine.domain.model.SinergiaPrincipalType;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaAceDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class SinergiaAceMapper implements InputObj2DomainObjMapper<SinergiaAceDTO, SinergiaAce> {

    @Autowired
    private SinergiaJobMapper zoonJobMapper;

    @Override
    public SinergiaAce inputRequestObj2DomainObj(SinergiaAceDTO inputRequest) {
        SinergiaAce zoonAce = new SinergiaAce();
        zoonAce.setId(stringToObjectId(inputRequest.getId()));
        zoonAce.setPrincipalType(SinergiaPrincipalType.fromValue(inputRequest.getPrincipalType()));
        if (inputRequest.getPrincipalSourceType() == null && zoonAce.getPrincipalType().equals(SinergiaPrincipalType.EVERYONE)) {
            zoonAce.setPrincipalSourceType(SinergiaPolicySourceType.NULL);
        } else if (inputRequest.getPrincipalSourceType() == null) {
            throw new IllegalArgumentException("PrincipalSourceType is required when PrincipalType is not " + SinergiaPrincipalType.EVERYONE.getLabel());
        } else {
            zoonAce.setPrincipalSourceType(SinergiaPolicySourceType.fromValue(inputRequest.getPrincipalSourceType()));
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
    public SinergiaAceDTO domainObj2InputRequestObj(SinergiaAce domainObject) {
        SinergiaAceDTO zoonAceDTO = new SinergiaAceDTO();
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
