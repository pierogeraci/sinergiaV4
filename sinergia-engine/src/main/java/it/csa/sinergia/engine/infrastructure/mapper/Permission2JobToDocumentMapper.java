package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Permission2Job;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Permission2JobDocument;
import org.springframework.stereotype.Component;

@Component
public class Permission2JobToDocumentMapper implements DomainObj2OutputObjMapper<Permission2Job, Permission2JobDocument> {

    @Override
    public Permission2JobDocument domainObj2OutputObject(Permission2Job domain) {
        Permission2JobDocument document = new Permission2JobDocument();

        document.setId(domain.getId());
        document.setPermissionId(domain.getPermissionId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public Permission2Job outputObj2DomainObj(Permission2JobDocument entity) {
        Permission2Job permission2Job = new Permission2Job();

        permission2Job.setId(entity.getId());
        permission2Job.setPermissionId(entity.getPermissionId());
        permission2Job.setChildrenIds(entity.getChildrenIds());

        return permission2Job;
    }
}
