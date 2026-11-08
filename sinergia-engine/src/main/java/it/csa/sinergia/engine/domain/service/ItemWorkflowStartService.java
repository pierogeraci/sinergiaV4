package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaWorkflowUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProcess;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import lombok.RequiredArgsConstructor;

import java.util.Map;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ITEM_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;

/** Avvio dopo la prima SALVA standard del Client; non cambia il contratto persist-only di SDK.saveItem. */
@RequiredArgsConstructor
public class ItemWorkflowStartService {
    private final SinergiaWorkflowUseCase workflowUseCase;
    private final MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    private final ItemDocumentMapper mapper;

    /** Valida prima della scrittura e persiste il contesto configurato, non quello del chiamante. */
    public void prepareCreatedItem(SinergiaEntity entity, Item item) {
        SinergiaProcess process = defaultWorkflow(entity).getProcess();
        if (process == null || process.getContainer() == null || process.getContainer().isBlank()
                || process.getJbpmId() == null || process.getJbpmId().isBlank()) {
            throw new IllegalArgumentException("Default workflow requires a container and process");
        }
        Object profile = item.getCurrentUserInfo().get(CURRENT_PROFILE);
        if (!(profile instanceof String value) || value.isBlank()) {
            throw new IllegalArgumentException("Current profile is required to start the workflow");
        }
        item.setContexVariable(item.getTenantId(), process.getContainer(), process.getJbpmId(), item.getCurrentUserInfo());
    }

    private SinergiaWorkflow defaultWorkflow(SinergiaEntity entity) {
        return entity.getDefaultWorkflow().orElseThrow(() ->
                new ResourceNotFoundBusinessException("Default workflow not found for entity: " + entity.getEntityName(),
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
    }

    public Item startCreatedItem(SinergiaEntity entity, Item item) {
        SinergiaWorkflow workflow = defaultWorkflow(entity);
        SinergiaProcess process = workflow.getProcess();
        // Container e processo sono configurazione server, non parametri rimandati dalla form.
        Map<String, Object> variables = WorkflowVariables.correlation(
                item.getId(), entity.getEntityName(), item.getCollectionName(), item.getTenantId());
        variables.putAll(WorkflowVariables.boundValues(workflow.getDataBindings(), item.getData()));
        workflowUseCase.signal(item.getId(), item.getTenantId(), item.getCollectionName(),
                process.getContainer(), process.getJbpmId(), null, null, process.getNodes(),
                (String) item.getCurrentUserInfo().get(CURRENT_PROFILE), Map.of(), variables);

        // Il nodo può essere già cambiato (o il processo già concluso): non restituire lo snapshot pre-avvio.
        ItemDocument document = mongoDbOutputPort.findById(
                item.getId(), item.getTenantId(), item.getCollectionName(), ItemDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException(
                        "Item after workflow start not found: " + item.getId(), RESOURCE_ITEM_NOT_FOUND_ERROR_CODE));
        Item started = mapper.outputObj2DomainObj(document);
        started.setContexVariable(item.getTenantId(), process.getContainer(), process.getJbpmId(), item.getCurrentUserInfo());
        started.getData().put("itemId", item.getId().toHexString());
        started.getData().put("jcrUUID", item.getId().toHexString());
        return started;
    }
}
