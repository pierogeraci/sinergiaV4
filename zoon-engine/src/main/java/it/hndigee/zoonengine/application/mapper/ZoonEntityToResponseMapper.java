package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonEntityResponseDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class ZoonEntityToResponseMapper implements InputObj2DomainObjMapper<ZoonEntityResponseDTO, ZoonEntity> {

    @Override
    public ZoonEntity inputRequestObj2DomainObj(ZoonEntityResponseDTO inputRequest) {
        ZoonEntity zoonEntity = new ZoonEntity();
        zoonEntity.setId(stringToObjectId(inputRequest.getId()));
        zoonEntity.setEntityName(inputRequest.getEntityName());
        zoonEntity.setLabelSingle(new Multilingual(inputRequest.getLabelSingleIT(), inputRequest.getLabelSingleEN()));
        zoonEntity.setZoonEntity(inputRequest.isZoonEntity());
        zoonEntity.setZoonDoc(inputRequest.isZoonDoc());
        zoonEntity.setZoonNote(inputRequest.isZoonNote());
        zoonEntity.setZoonAttachment(inputRequest.isZoonAttachment());
        zoonEntity.setZoonTag(inputRequest.isZoonTag());
        zoonEntity.setZoonFolder(inputRequest.isZoonFolder());
        // Null = non specificato: resta null nel dominio e vale come visibile.
        zoonEntity.setShowInClientCatalog(inputRequest.getShowInClientCatalog());
        zoonEntity.setSystemEntity(inputRequest.isSystemEntity());
        zoonEntity.setStatus(ZoonEntity.ZoonEntityStatus.fromValue(inputRequest.getDeliveryStatus()));
        return zoonEntity;
    }

    @Override
    public ZoonEntityResponseDTO domainObj2InputRequestObj(ZoonEntity domainObject) {
        ZoonEntityResponseDTO response = new ZoonEntityResponseDTO();
        response.setId(objectIdToString(domainObject.getId()));
        response.setEntityName(domainObject.getEntityName());
        response.setLabelSingleIT(domainObject.getLabelSingle().getIt());
        response.setLabelSingleEN(domainObject.getLabelSingle().getEn());
        response.setZoonEntity(domainObject.isZoonEntity());
        response.setZoonDoc(domainObject.isZoonDoc());
        response.setZoonNote(domainObject.isZoonNote());
        response.setZoonAttachment(domainObject.isZoonAttachment());
        response.setZoonTag(domainObject.isZoonTag());
        response.setZoonFolder(domainObject.isZoonFolder());
        response.setShowInClientCatalog(domainObject.isShownInClientCatalog());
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
