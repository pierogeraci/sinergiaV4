package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Layout2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Layout2EntityDocument;
import org.springframework.stereotype.Component;

@Component
public class Layout2EntityToDocumentMapper implements DomainObj2OutputObjMapper<Layout2Entity, Layout2EntityDocument> {

    @Override
    public Layout2EntityDocument domainObj2OutputObject(Layout2Entity domain) {
        Layout2EntityDocument doc = new Layout2EntityDocument();
        doc.setId(domain.getId());
        doc.setLayoutId(domain.getLayoutId());
        doc.setChildrenIds(domain.getChildrenIds());
        return doc;
    }

    @Override
    public Layout2Entity outputObj2DomainObj(Layout2EntityDocument entity) {
        Layout2Entity layout2Entity = new Layout2Entity();
        layout2Entity.setId(entity.getId());
        layout2Entity.setLayoutId(entity.getLayoutId());
        layout2Entity.setChildrenIds(entity.getChildrenIds());
        return layout2Entity;
    }
}
