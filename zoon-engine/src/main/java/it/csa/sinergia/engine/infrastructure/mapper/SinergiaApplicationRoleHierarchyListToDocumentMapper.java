package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaApplicationRoleHierarchyList;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaApplicationRoleHierarchyListDocument;
import org.springframework.stereotype.Component;

@Component
public class SinergiaApplicationRoleHierarchyListToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaApplicationRoleHierarchyList, SinergiaApplicationRoleHierarchyListDocument> {

    @Override
    public SinergiaApplicationRoleHierarchyListDocument domainObj2OutputObject(SinergiaApplicationRoleHierarchyList domain) {
        SinergiaApplicationRoleHierarchyListDocument document = new SinergiaApplicationRoleHierarchyListDocument();

        document.setId(domain.getId());
        document.setApplicationRoleId(domain.getApplicationRoleId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public SinergiaApplicationRoleHierarchyList outputObj2DomainObj(SinergiaApplicationRoleHierarchyListDocument entity) {
        SinergiaApplicationRoleHierarchyList zoonApplicationRoleHierarchyList = new SinergiaApplicationRoleHierarchyList();

        zoonApplicationRoleHierarchyList.setId(entity.getId());
        zoonApplicationRoleHierarchyList.setApplicationRoleId(entity.getApplicationRoleId());
        zoonApplicationRoleHierarchyList.setChildrenIds(entity.getChildrenIds());

        return zoonApplicationRoleHierarchyList;
    }
}
