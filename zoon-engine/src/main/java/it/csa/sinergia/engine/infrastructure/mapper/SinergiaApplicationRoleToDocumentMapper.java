package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaApplicationRole;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaApplicationRoleDocument;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class SinergiaApplicationRoleToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaApplicationRole, SinergiaApplicationRoleDocument> {

    private final SinergiaJobDocumentMapper zoonJobDocumentMapper;

    public SinergiaApplicationRoleToDocumentMapper(SinergiaJobDocumentMapper zoonJobDocumentMapper) {
        this.zoonJobDocumentMapper = zoonJobDocumentMapper;
    }

    @Override
    public SinergiaApplicationRoleDocument domainObj2OutputObject(SinergiaApplicationRole domain) {
        SinergiaApplicationRoleDocument document = new SinergiaApplicationRoleDocument();
        document.setId(domain.getId());
        document.setParentId(domain.getParentId());
        document.setRoleName(domain.getRoleName());
        document.setDescription(domain.getDescription());
        if (domain.getZoonJobs() != null) {
            document.setZoonJobs(new ArrayList<>(
                    domain.getZoonJobs().stream()
                            .map(zoonJobDocumentMapper::domainObj2OutputObject)
                            .toList()
            ));
        }
       return document;
    }

    @Override
    public SinergiaApplicationRole outputObj2DomainObj(SinergiaApplicationRoleDocument document) {
        SinergiaApplicationRole zoonApplicationRole = new SinergiaApplicationRole();
        zoonApplicationRole.setId(document.getId());
        zoonApplicationRole.setParentId(document.getParentId());
        zoonApplicationRole.setRoleName(document.getRoleName());
        zoonApplicationRole.setDescription(document.getDescription());
        zoonApplicationRole.setCreationDate(document.getCreationDate());
        zoonApplicationRole.setModificationDate(document.getModificationDate());
        if (document.getZoonJobs() != null) {
            zoonApplicationRole.setZoonJobs(new ArrayList<>(
                    document.getZoonJobs().stream()
                            .map(zoonJobDocumentMapper::outputObj2DomainObj)
                            .toList()
            ));
        }
        return zoonApplicationRole;
    }
}
