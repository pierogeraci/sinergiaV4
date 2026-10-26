package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import java.nio.charset.StandardCharsets;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_PROCESS_IMAGE_NOT_FOUND_ERROR_CODE;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.LocalizationsDescriptor;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.LocalizedMessage;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.OthersToDoChartDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.model.search.SearchSortDirection.DESC;
import static it.csa.sinergia.engine.domain.model.search.SearchType.MY_ITEMS;
import static it.csa.sinergia.engine.domain.model.search.SearchType.OTHER_ITEMS;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.DATA;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_INSTANCE_ID;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.KEY;

@RequiredArgsConstructor
public class UtilityService implements UtilityUseCase {

    private final SinergiaWorkflowUseCase zoonWorkflowUseCase;
    private final ItemUseCase itemUseCase;
    private final SinergiaEntityUseCase sinergiaEntityUseCase;
    private final GroupManagementInterface groupManagementInterface;
    private final RoleManagementInterface roleManagementInterface;
    private final SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;

    @Value("${sinergia.engine.config.search.page-size}")
    private int pageSize;

    @Value("${sinergia.engine.config.search.page-number}")
    private int pageNumber;

    @Override
    public byte[] getWorkflowImage(String itemId, String tenantId, String collectionName) {
        ItemDocument itemDocument = itemUseCase.getItemDocument(itemId, tenantId, collectionName);
        // Il riepilogo del task è autorevole; data.workflow può essere vuoto sugli item correnti.
        Long instanceId = itemDocument.getTaskSummary() == null
                ? null : itemDocument.getTaskSummary().getProcessInstanceId();
        if (instanceId == null) {
            var workflow = itemDocument.getData() == null ? null : itemDocument.getWorkflowPropertyList();
            if (workflow != null && !workflow.isEmpty()) {
                Object value = workflow.get(0).get(PROPERTY_INSTANCE_ID);
                if (value != null) {
                    try {
                        instanceId = Long.valueOf(value.toString());
                    } catch (NumberFormatException ignored) {
                        // Un riferimento legacy malformato non identifica un'istanza.
                    }
                }
            }
        }
        if (instanceId == null || instanceId <= 0 || itemDocument.getContainerId() == null) {
            throw new ResourceNotFoundBusinessException("Workflow instance not available for item",
                    RESOURCE_PROCESS_IMAGE_NOT_FOUND_ERROR_CODE);
        }
        String processId = itemDocument.getProcessId();
        if (processId == null && itemDocument.getTaskSummary() != null) {
            processId = itemDocument.getTaskSummary().getProcessId();
        }
        String itemNodeId = null;
        String itemTaskStatus = null;
        var taskSummary = itemDocument.getTaskSummary();
        if (taskSummary != null && instanceId.equals(taskSummary.getProcessInstanceId())) {
            itemTaskStatus = taskSummary.getStatus();
            if (taskSummary.getZoonWorkflowNode() != null) {
                itemNodeId = taskSummary.getZoonWorkflowNode().getUniqueId();
            }
        }
        return zoonWorkflowUseCase.getProcessImage(
                        tenantId, itemDocument.getContainerId(), processId, instanceId, itemNodeId, itemTaskStatus)
                .getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public LocalizationsDescriptor getAllTranslations(String tenantId) {

        LocalizationsDescriptor localizationsDescriptor = new LocalizationsDescriptor();
        List<SinergiaEntity> sinergiaEntityList = sinergiaEntityUseCase.findAllSinergiaEntityModel(tenantId);
        for (SinergiaEntity sinergiaEntity : sinergiaEntityList) {

            String entityName = sinergiaEntity.getEntityName();
            LocalizedMessage localMessage = new LocalizedMessage();
            localMessage.setKey(entityName);
            localMessage.setTranslations(sinergiaEntity.getLabelSingle().toMap());
            localMessage.setDeletable(Boolean.TRUE);
            localizationsDescriptor.putEntry(localMessage);

            sinergiaEntity.getProperties()
                    .forEach(zoonProperty -> {
                        LocalizedMessage localizedMessage = new LocalizedMessage();
                        localizedMessage.setKey(getKey("pr", entityName, zoonProperty.getPropertyName()));
                        localizedMessage.setTranslations(zoonProperty.getLabel().toMap());
                        localizedMessage.setDeletable(Boolean.TRUE);
                        localizationsDescriptor.putEntry(localizedMessage);
                    });

            sinergiaEntity.getStructuredProperties()
                    .forEach(zoonStructuredProperty -> {
                        LocalizedMessage localizedMessage = new LocalizedMessage();
                        localizedMessage.setKey(getKey("sp", entityName, zoonStructuredProperty.getName()));
                        localizedMessage.setTranslations(zoonStructuredProperty.getLabel().toMap());
                        localizedMessage.setDeletable(Boolean.TRUE);
                        localizationsDescriptor.putEntry(localizedMessage);
                    });

            sinergiaEntity.getActions()
                    .forEach(zoonAction -> {
                        LocalizedMessage localizedMessage = new LocalizedMessage();
                        localizedMessage.setKey(getKey("ac", entityName, zoonAction.getName()));
                        localizedMessage.setTranslations(zoonAction.getLabel().toMap());
                        localizedMessage.setDeletable(Boolean.TRUE);
                        localizationsDescriptor.putEntry(localizedMessage);
                    });

            sinergiaEntity.getWorkflows().forEach(zoonWorkflow ->
                    zoonWorkflow.getProcess().getNodes().forEach(
                            zoonNode -> {
                                LocalizedMessage localizedMessage = new LocalizedMessage();
                                localizedMessage.setKey(getKey("st", entityName, zoonNode.getLabel().getIt()));
                                localizedMessage.setTranslations(zoonNode.getLabel().toMap());
                                localizedMessage.setDeletable(Boolean.TRUE);
                                localizationsDescriptor.putEntry(localizedMessage);

                            }));

        }

        List<GroupModel> allGroups = groupManagementInterface.getAllGroups(tenantId);
        allGroups.forEach(groupModel -> {
            LocalizedMessage localizedMessage = new LocalizedMessage();
            localizedMessage.setKey(getKey("organizationGroup", groupModel.getName()));
            localizedMessage.setTranslations(new Multilingual(groupModel.getLabel()).toMap());
            localizedMessage.setDeletable(Boolean.TRUE);
            localizationsDescriptor.putEntry(localizedMessage);
        });


        List<RoleModel> allRoles = roleManagementInterface.getAllRoles(tenantId);
        allRoles.forEach(roleModel -> {
            LocalizedMessage localizedMessage = new LocalizedMessage();
            localizedMessage.setKey(getKey("role", roleModel.getName()));
            localizedMessage.setTranslations(new Multilingual(roleModel.getLabel()).toMap());
            localizedMessage.setDeletable(Boolean.TRUE);
            localizationsDescriptor.putEntry(localizedMessage);
        });

        List<SinergiaApplicationRoleResponseDTO> allApplicationRole = zoonApplicationRoleUseCase.findAll(tenantId);
        allApplicationRole.forEach(dto -> {
            LocalizedMessage localizedMessage = new LocalizedMessage();
            String applRoleName = dto.getRoleName();
            localizedMessage.setKey(getKey("roleDefinition", applRoleName));
            localizedMessage.setTranslations(new Multilingual(applRoleName).toMap());
            localizedMessage.setDeletable(Boolean.TRUE);
            localizationsDescriptor.putEntry(localizedMessage);
        });

        return localizationsDescriptor;
    }

    private String getKey(String key, String name) {
        return key + "." + name;
    }

    @Override
    public List<OthersToDoChartDTO> getOthersToDoChart(String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException {
        return getToDoChart(tenantId, currentUserInfo, it.csa.sinergia.engine.domain.model.search.SearchType.OTHER_ITEMS);
    }

    @Override
    public List<OthersToDoChartDTO> getMyActionToDoChart(String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException {
        return getToDoChart(tenantId, currentUserInfo, MY_ITEMS);
    }

    private List<OthersToDoChartDTO> getToDoChart(String tenantId, Map<String, Object> currentUserInfo,
                                                  it.csa.sinergia.engine.domain.model.search.SearchType searchType) throws CloneNotSupportedException {
        SearchCriteriaDTO searchCriteria = new SearchCriteriaDTO();
        searchCriteria.setPageSize(pageSize);
        searchCriteria.setPageNumber(pageNumber);
        // il titolo è un campo dentro data: ordinare su "title" ordinerebbe su un campo
        // inesistente nei documenti, lasciando i risultati nell'ordine naturale di Mongo
        searchCriteria.setSortOrder(new SearchSortOrder(DATA + PROPERTY_TITLE, DESC));

        // Ambito di ricerca dei grafici: tutte le entità accessibili al profilo, comprese quelle
        // escluse dal catalogo dei tab. Un'entità senza tab resta raggiungibile dal suo genitore,
        // quindi le sue attività devono continuare a comparire nei conteggi.
        List<String> allCustomEntitiesForProfile = itemUseCase.getAllAccessibleEntitiesForProfile(currentUserInfo, tenantId).stream()
                .map(map -> (String) map.get(KEY)).toList();
        searchCriteria.setEntityList(allCustomEntitiesForProfile);
        searchCriteria.setSearchType(searchType);
        searchCriteria.setFilters(new java.util.ArrayList<>());

        List<ItemDTO> itemDTOList = itemUseCase.search(searchCriteria, tenantId, currentUserInfo);

        Map<String, Long> countByEntity = itemDTOList.stream()
                .collect(Collectors.groupingBy(ItemDTO::getEntityName, Collectors.counting()));

        return countByEntity.entrySet().stream()
                .map(entry -> {
                    OthersToDoChartDTO dto = new OthersToDoChartDTO();
                    String entityName = entry.getKey();
                    dto.setEntityName(entityName);
                    dto.setValue(entry.getValue());
                    SinergiaEntity sinergiaEntity = sinergiaEntityUseCase.findByNameLastVersion(entityName, tenantId);
                    dto.setEntityLabelMultilingual(sinergiaEntity.getLabelSingle());
                    dto.setColor(sinergiaEntity.getColor());
                    return dto;
                })
                .toList();
    }

    private String getKey(String prefix, String enttityName, String popertyName) {
        return prefix + "." + enttityName + "." + popertyName;
    }

}
