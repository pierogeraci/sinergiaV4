package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.ZoonApplicationRoleHierarchyList;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonApplicationRoleHierarchyListDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonApplicationRoleHierarchyListToDocumentMapper implements DomainObj2OutputObjMapper<ZoonApplicationRoleHierarchyList, ZoonApplicationRoleHierarchyListDocument> {

    @Override
    public ZoonApplicationRoleHierarchyListDocument domainObj2OutputObject(ZoonApplicationRoleHierarchyList domain) {
        ZoonApplicationRoleHierarchyListDocument document = new ZoonApplicationRoleHierarchyListDocument();

        document.setId(domain.getId());
        document.setApplicationRoleId(domain.getApplicationRoleId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public ZoonApplicationRoleHierarchyList outputObj2DomainObj(ZoonApplicationRoleHierarchyListDocument entity) {
        ZoonApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new ZoonApplicationRoleHierarchyList();

        zoonApplicationRoleHierarchyList.setId(entity.getId());
        zoonApplicationRoleHierarchyList.setApplicationRoleId(entity.getApplicationRoleId());
        zoonApplicationRoleHierarchyList.setChildrenIds(entity.getChildrenIds());

        return zoonApplicationRoleHierarchyList;
    }
}
