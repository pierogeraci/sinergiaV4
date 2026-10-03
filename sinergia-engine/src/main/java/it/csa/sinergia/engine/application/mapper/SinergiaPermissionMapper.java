package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaPermissionDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class SinergiaPermissionMapper implements InputObj2DomainObjMapper<SinergiaPermissionDTO, SinergiaPermission> {

    private final ComponentMapper componentMapper;

    public SinergiaPermissionMapper(ComponentMapper componentMapper) {
        this.componentMapper = componentMapper;
    }

    @Override
    public SinergiaPermission inputRequestObj2DomainObj(SinergiaPermissionDTO inputRequest) {
        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(stringToObjectId(inputRequest.getId()));
        zoonPermission.setName(inputRequest.getName());
        zoonPermission.setLabel(inputRequest.getLabel());
        zoonPermission.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        if (inputRequest.getReadableComponent() != null) {
           zoonPermission.setReadableComponent(
               inputRequest.getReadableComponent().stream()
                       .map(componentMapper::inputRequestObj2DomainObj)
                   .toList()
           );
        } else {
            zoonPermission.setReadableComponent(null);
        }
        if (inputRequest.getWritableComponent() != null) {
            zoonPermission.setWritableComponent(
                inputRequest.getWritableComponent().stream()
                    .map(componentMapper::inputRequestObj2DomainObj)
                    .toList()
            );
        } else {
            zoonPermission.setWritableComponent(null);
        }
        if (inputRequest.getAddableComponent() != null) {
            zoonPermission.setAddableComponent(
                inputRequest.getAddableComponent().stream()
                    .map(componentMapper::inputRequestObj2DomainObj)
                    .toList()
            );
        } else {
            zoonPermission.setAddableComponent(null);
        }
        if (inputRequest.getRemovableComponent() != null) {
            zoonPermission.setRemovableComponent(
                inputRequest.getRemovableComponent().stream()
                    .map(componentMapper::inputRequestObj2DomainObj)
                    .toList()
            );
        } else {
            zoonPermission.setRemovableComponent(null);
        }
        zoonPermission.setTagAddable(inputRequest.isTagAddable());
        zoonPermission.setTagRemovable(inputRequest.isTagRemovable());

        return zoonPermission;
    }

    @Override
    public SinergiaPermissionDTO domainObj2InputRequestObj(SinergiaPermission domainObject) {
        SinergiaPermissionDTO dto = new SinergiaPermissionDTO();
        dto.setId(objectIdToString(domainObject.getId()));
        dto.setName(domainObject.getName());
        dto.setLabel(domainObject.getLabel());
        dto.setEntityId(objectIdToString(domainObject.getEntityId()));
        if (domainObject.getReadableComponent() != null) {
            dto.setReadableComponent(
                domainObject.getReadableComponent().stream()
                    .map(componentMapper::domainObj2InputRequestObj)
                    .toList()
            );
        } else {
            dto.setReadableComponent(null);
        }
        if (domainObject.getWritableComponent() != null) {
            dto.setWritableComponent(
                domainObject.getWritableComponent().stream()
                    .map(componentMapper::domainObj2InputRequestObj)
                    .toList()
            );
        } else {
            dto.setWritableComponent(null);
        }
        if (domainObject.getAddableComponent() != null) {
            dto.setAddableComponent(
                domainObject.getAddableComponent().stream()
                    .map(componentMapper::domainObj2InputRequestObj)
                    .toList()
            );
        } else {
            dto.setAddableComponent(null);
        }
        if (domainObject.getRemovableComponent() != null) {
            dto.setRemovableComponent(
                domainObject.getRemovableComponent().stream()
                    .map(componentMapper::domainObj2InputRequestObj)
                    .toList()
            );
        } else {
            dto.setRemovableComponent(null);
        }
        dto.setTagAddable(domainObject.isTagAddable());
        dto.setTagRemovable(domainObject.isTagRemovable());

        dto.setCreationUser(domainObject.getCreationUser());
        dto.setCreationDate(domainObject.getCreationDate());
        dto.setModificationUser(domainObject.getModificationUser());
        dto.setModificationDate(domainObject.getModificationDate());

        return dto;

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
