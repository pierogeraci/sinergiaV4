package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class SinergiaEntityToResponseMapper implements InputObj2DomainObjMapper<SinergiaEntityResponseDTO, SinergiaEntity> {

    @Override
    public SinergiaEntity inputRequestObj2DomainObj(SinergiaEntityResponseDTO inputRequest) {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setId(stringToObjectId(inputRequest.getId()));
        sinergiaEntity.setEntityName(inputRequest.getEntityName());
        sinergiaEntity.setLabelSingle(new Multilingual(inputRequest.getLabelSingleIT(), inputRequest.getLabelSingleEN()));
        sinergiaEntity.setSinergiaEntity(inputRequest.isSinergiaEntity());
        sinergiaEntity.setSinergiaDoc(inputRequest.isSinergiaDoc());
        sinergiaEntity.setSinergiaNote(inputRequest.isSinergiaNote());
        sinergiaEntity.setSinergiaAttachment(inputRequest.isSinergiaAttachment());
        sinergiaEntity.setSinergiaTag(inputRequest.isSinergiaTag());
        sinergiaEntity.setSinergiaFolder(inputRequest.isSinergiaFolder());
        // Null = non specificato: resta null nel dominio e vale come visibile.
        sinergiaEntity.setShowInClientCatalog(inputRequest.getShowInClientCatalog());
        sinergiaEntity.setShowAuditColumns(inputRequest.getShowAuditColumns());
        sinergiaEntity.setSystemEntity(inputRequest.isSystemEntity());
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.fromValue(inputRequest.getDeliveryStatus()));
        return sinergiaEntity;
    }

    @Override
    public SinergiaEntityResponseDTO domainObj2InputRequestObj(SinergiaEntity domainObject) {
        SinergiaEntityResponseDTO response = new SinergiaEntityResponseDTO();
        response.setId(objectIdToString(domainObject.getId()));
        response.setEntityName(domainObject.getEntityName());
        response.setLabelSingleIT(domainObject.getLabelSingle().getIt());
        response.setLabelSingleEN(domainObject.getLabelSingle().getEn());
        response.setSinergiaEntity(domainObject.isSinergiaEntity());
        response.setSinergiaDoc(domainObject.isSinergiaDoc());
        response.setSinergiaNote(domainObject.isSinergiaNote());
        response.setSinergiaAttachment(domainObject.isSinergiaAttachment());
        response.setSinergiaTag(domainObject.isSinergiaTag());
        response.setSinergiaFolder(domainObject.isSinergiaFolder());
        response.setShowInClientCatalog(domainObject.isShownInClientCatalog());
        response.setShowAuditColumns(domainObject.isAuditColumnsShown());
        response.setSystemEntity(domainObject.isSystemEntity());
        response.setDeliveryStatus(domainObject.getStatus().getValue());
        return response;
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
