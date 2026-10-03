package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaEntityHierarchyList;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityHierarchyListDocument;
import org.springframework.stereotype.Component;

@Component
public class SinergiaEntityHierarchyListToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaEntityHierarchyList, SinergiaEntityHierarchyListDocument> {

    @Override
    public SinergiaEntityHierarchyListDocument domainObj2OutputObject(SinergiaEntityHierarchyList domain) {
        SinergiaEntityHierarchyListDocument document = new SinergiaEntityHierarchyListDocument();

        document.setId(domain.getId());
        document.setEntityId(domain.getEntityId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public SinergiaEntityHierarchyList outputObj2DomainObj(SinergiaEntityHierarchyListDocument entity) {
        SinergiaEntityHierarchyList sinergiaEntityHierarchyList = new SinergiaEntityHierarchyList();

        sinergiaEntityHierarchyList.setId(entity.getId());
        sinergiaEntityHierarchyList.setEntityId(entity.getEntityId());
        sinergiaEntityHierarchyList.setChildrenIds(entity.getChildrenIds());
        return sinergiaEntityHierarchyList;
    }
}
