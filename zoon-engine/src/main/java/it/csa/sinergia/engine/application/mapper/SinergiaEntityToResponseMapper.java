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
        SinergiaEntity zoonEntity = new SinergiaEntity();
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
        zoonEntity.setStatus(SinergiaEntity.ZoonEntityStatus.fromValue(inputRequest.getDeliveryStatus()));
        return zoonEntity;
    }

    @Override
    public SinergiaEntityResponseDTO domainObj2InputRequestObj(SinergiaEntity domainObject) {
        SinergiaEntityResponseDTO response = new SinergiaEntityResponseDTO();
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
