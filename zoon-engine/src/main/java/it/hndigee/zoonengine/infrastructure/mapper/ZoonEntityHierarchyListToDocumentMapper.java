package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.ZoonEntityHierarchyList;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonEntityHierarchyListDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonEntityHierarchyListToDocumentMapper implements DomainObj2OutputObjMapper<ZoonEntityHierarchyList, ZoonEntityHierarchyListDocument> {

    @Override
    public ZoonEntityHierarchyListDocument domainObj2OutputObject(ZoonEntityHierarchyList domain) {
        ZoonEntityHierarchyListDocument document = new ZoonEntityHierarchyListDocument();

        document.setId(domain.getId());
        document.setEntityId(domain.getEntityId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public ZoonEntityHierarchyList outputObj2DomainObj(ZoonEntityHierarchyListDocument entity) {
        ZoonEntityHierarchyList zoonEntityHierarchyList = new ZoonEntityHierarchyList();

        zoonEntityHierarchyList.setId(entity.getId());
        zoonEntityHierarchyList.setEntityId(entity.getEntityId());
        zoonEntityHierarchyList.setChildrenIds(entity.getChildrenIds());
        return zoonEntityHierarchyList;
    }
}
