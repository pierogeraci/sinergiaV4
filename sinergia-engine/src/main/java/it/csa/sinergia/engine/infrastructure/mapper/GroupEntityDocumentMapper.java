package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.infrastructure.persistence.entity.GroupSinergiaDocument;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;

import static it.csa.sinergia.engine.infrastructure.mapper.MapperUtility.mapChildren;

@Component
public class GroupEntityDocumentMapper implements DomainObj2OutputObjMapper<GroupModel, GroupSinergiaDocument> {


    @Autowired
    RoleEntityDocumentMapper roleEntityDocumentMapper;

    @Override
    public GroupSinergiaDocument domainObj2OutputObject(GroupModel domain) {

        GroupSinergiaDocument groupSinergiaDocument = new GroupSinergiaDocument();
        if (domain.getId() != null && !domain.getId().isBlank() && !domain.getId().equals("null")) {
            groupSinergiaDocument.setId(new ObjectId(domain.getId()));
            groupSinergiaDocument.setKeycloakId(domain.getKeycloakId());
        } else {
            groupSinergiaDocument.setId(new ObjectId());
            groupSinergiaDocument.setKeycloakId(domain.getId());
        }
        groupSinergiaDocument.setContainerGroup(domain.getContainerGroup());
        groupSinergiaDocument.setEnabled(domain.isEnabled());
        groupSinergiaDocument.setSearchable(domain.isSearchable());
        groupSinergiaDocument.setGroupName(domain.getName());
        groupSinergiaDocument.setParentId(domain.getParentId());
        groupSinergiaDocument.setModificationUser(domain.getModificationUser());
        groupSinergiaDocument.setCreationUser(domain.getCreationUser());
        groupSinergiaDocument.setCreationDate(domain.getCreationDate());
        groupSinergiaDocument.setModificationDate(domain.getModificationDate());
        groupSinergiaDocument.setCancellationUser(domain.getCancellationUser());
        groupSinergiaDocument.setCancellationDate(domain.getCancellationDate());
        groupSinergiaDocument.setTenantId(domain.getTenantId());
        groupSinergiaDocument.setLabel(domain.getLabel());
        if (domain.getChildrenGroups() != null && !domain.getChildrenGroups().isEmpty()) {
            groupSinergiaDocument.setChildrenGroups(
                    mapChildren(domain.getChildrenGroups(), this::domainObj2OutputObject)
            );
        }
        else {
            groupSinergiaDocument.setChildrenGroups(new ArrayList<>());
        }
        if (domain.getChildrenRoles() != null && !domain.getChildrenRoles().isEmpty()) {
            groupSinergiaDocument.setChildrenRoles(
                    mapChildren(domain.getChildrenRoles(), roleEntityDocumentMapper::domainObj2OutputObject)
            );
        }
        else {
            groupSinergiaDocument.setChildrenRoles(new ArrayList<>());
        }
        if (domain.getFlatChildrenSet() != null && !domain.getFlatChildrenSet().isEmpty()) {
            domain.getFlatChildrenSet().forEach(flatChildren -> {
                if (groupSinergiaDocument.getFlatChildrenIds() == null) {
                    groupSinergiaDocument.setFlatChildrenIds(new HashSet<>());
                }
                groupSinergiaDocument.getFlatChildrenIds().add(new ObjectId(flatChildren));
            });
        }
        else {
            groupSinergiaDocument.setFlatChildrenIds(new HashSet<>());
        }
        return groupSinergiaDocument;
    }

    @Override
    public GroupModel outputObj2DomainObj(GroupSinergiaDocument entity) {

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
