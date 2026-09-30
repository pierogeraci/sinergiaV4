package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.ZoonApplicationRole;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonApplicationRoleDocument;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class ZoonApplicationRoleToDocumentMapper implements DomainObj2OutputObjMapper<ZoonApplicationRole, ZoonApplicationRoleDocument> {

    private final ZoonJobDocumentMapper zoonJobDocumentMapper;

    public ZoonApplicationRoleToDocumentMapper(ZoonJobDocumentMapper zoonJobDocumentMapper) {
        this.zoonJobDocumentMapper = zoonJobDocumentMapper;
    }

    @Override
    public ZoonApplicationRoleDocument domainObj2OutputObject(ZoonApplicationRole domain) {
        ZoonApplicationRoleDocument document = new ZoonApplicationRoleDocument();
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
    public ZoonApplicationRole outputObj2DomainObj(ZoonApplicationRoleDocument document) {
        ZoonApplicationRole zoonApplicationRole = new ZoonApplicationRole();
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
