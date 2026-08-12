package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.GroupModel;
import it.hndigee.zoonengine.infrastructure.persistence.entity.GroupZoonDocument;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;

import static it.hndigee.zoonengine.infrastructure.mapper.MapperUtility.mapChildren;

@Component
public class GroupEntityDocumentMapper implements DomainObj2OutputObjMapper<GroupModel, GroupZoonDocument> {


    @Autowired
    RoleEntityDocumentMapper roleEntityDocumentMapper;

    @Override
    public GroupZoonDocument domainObj2OutputObject(GroupModel domain) {

        GroupZoonDocument groupZoonDocument = new GroupZoonDocument();
        if (domain.getId() != null && !domain.getId().isBlank() && !domain.getId().equals("null")) {
            groupZoonDocument.setId(new ObjectId(domain.getId()));
            groupZoonDocument.setKeycloakId(domain.getKeycloakId());
        } else {
            groupZoonDocument.setId(new ObjectId());
            groupZoonDocument.setKeycloakId(domain.getId());
        }
        groupZoonDocument.setContainerGroup(domain.getContainerGroup());
        groupZoonDocument.setEnabled(domain.isEnabled());
        groupZoonDocument.setSearchable(domain.isSearchable());
        groupZoonDocument.setGroupName(domain.getName());
        groupZoonDocument.setParentId(domain.getParentId());
        groupZoonDocument.setModificationUser(domain.getModificationUser());
        groupZoonDocument.setCreationUser(domain.getCreationUser());
        groupZoonDocument.setCreationDate(domain.getCreationDate());
        groupZoonDocument.setModificationDate(domain.getModificationDate());
        groupZoonDocument.setCancellationUser(domain.getCancellationUser());
        groupZoonDocument.setCancellationDate(domain.getCancellationDate());
        groupZoonDocument.setTenantId(domain.getTenantId());
        groupZoonDocument.setLabel(domain.getLabel());
        if (domain.getChildrenGroups() != null && !domain.getChildrenGroups().isEmpty()) {
            groupZoonDocument.setChildrenGroups(
                    mapChildren(domain.getChildrenGroups(), this::domainObj2OutputObject)
            );
        }
        else {
            groupZoonDocument.setChildrenGroups(new ArrayList<>());
        }
        if (domain.getChildrenRoles() != null && !domain.getChildrenRoles().isEmpty()) {
            groupZoonDocument.setChildrenRoles(
                    mapChildren(domain.getChildrenRoles(), roleEntityDocumentMapper::domainObj2OutputObject)
            );
        }
        else {
            groupZoonDocument.setChildrenRoles(new ArrayList<>());
        }
        if (domain.getFlatChildrenSet() != null && !domain.getFlatChildrenSet().isEmpty()) {
            domain.getFlatChildrenSet().forEach(flatChildren -> {
                if (groupZoonDocument.getFlatChildrenIds() == null) {
                    groupZoonDocument.setFlatChildrenIds(new HashSet<>());
                }
                groupZoonDocument.getFlatChildrenIds().add(new ObjectId(flatChildren));
            });
        }
        else {
            groupZoonDocument.setFlatChildrenIds(new HashSet<>());
        }
        return groupZoonDocument;
    }

    @Override
    public GroupModel outputObj2DomainObj(GroupZoonDocument entity) {

        GroupModel groupModel = new GroupModel();
        groupModel.setId(entity.getId().toString());
        groupModel.setContainerGroup(entity.getContainerGroup());
        groupModel.setEnabled(entity.isEnabled());
        groupModel.setSearchable(entity.isSearchable());
        groupModel.setName(entity.getGroupName());
        groupModel.setKeycloakId(entity.getKeycloakId());
        groupModel.setParentId(entity.getParentId());
        groupModel.setCreationUser(entity.getCreationUser());
        groupModel.setModificationUser(entity.getModificationUser());
        groupModel.setCreationDate(entity.getCreationDate());
        groupModel.setModificationDate(entity.getModificationDate());
        groupModel.setCancellationUser(entity.getCancellationUser());
        groupModel.setCancellationDate(entity.getCancellationDate());
        groupModel.setTenantId(entity.getTenantId());
        groupModel.setLabel(entity.getLabel());
        if (entity.getChildrenGroups() != null && !entity.getChildrenGroups().isEmpty()) {
            groupModel.setChildrenGroups(
                    mapChildren(entity.getChildrenGroups(), this::outputObj2DomainObj)
            );
        }
        else {
            groupModel.setChildrenGroups(new ArrayList<>());
        }

        if (entity.getChildrenRoles() != null && !entity.getChildrenRoles().isEmpty()) {
            groupModel.setChildrenRoles(
                    mapChildren(entity.getChildrenRoles(), roleEntityDocumentMapper::outputObj2DomainObj)
            );
        }
        else {
            groupModel.setChildrenRoles(new ArrayList<>());
        }

        if (entity.getFlatChildrenIds() != null && !entity.getFlatChildrenIds().isEmpty()) {
            entity.getFlatChildrenIds().forEach(flatChildren -> {
                groupModel.getFlatChildrenSet().add(flatChildren.toString());
            });
        }
        else {
            groupModel.setFlatChildrenSet(new HashSet<>());
        }

        return groupModel;
    }
}
