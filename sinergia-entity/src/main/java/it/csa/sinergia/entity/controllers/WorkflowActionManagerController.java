package it.csa.sinergia.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.entity.aop.annotations.TrackTime;
import it.csa.sinergia.entity.model.dto.RuleDTO;
import it.csa.sinergia.entity.services.WorkflowActionService;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_WORKFLOW_ACTION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/jcr/entities/workflow/actions")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_WORKFLOW_ACTION)
public class WorkflowActionManagerController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param service {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public WorkflowActionManagerController(WorkflowActionService service) {
        this.service = service;
    }

    private final WorkflowActionService service;

    /**
     * {@value ConstantsDoc#DOC_RUN_ACTION}
     *
     * @param actionName {@value ConstantsDoc#DOC_USED_ACTION_NAME}
     * @param itemIdList {@value ConstantsDoc#DOC_USED_ITEM_JCR_UUID_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/run/")
    @Operation(description = ConstantsSwagger.SWAGGER_RUN_ACTION)
    public ResponseEntity<List<LinkedHashMap<String, Object>>> runActionOnItems(@Parameter(description = ConstantsDoc.DOC_USED_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                                                @Parameter(description = ConstantsDoc.COLLECTION_NAME, required = true) @RequestHeader() String collectionName,
                                                                                @Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestBody() List<String> itemIdList) {
        return new ResponseEntity<>(service.runActionOnItems(actionName, itemIdList, collectionName), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_RUN_ACTION_DETAIL}
     *
     * @param actionName  {@value ConstantsDoc#DOC_USED_ACTION_NAME}
     * @param containerId {@value ConstantsDoc#DOC_USED_CONTAINER_ID}
     * @param item        {@value ConstantsDoc#DOC_USED_JCR_ITEM}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/run/items/")
    @Operation(description = ConstantsSwagger.SWAGGER_RUN_ACTION_DETAIL)
    @Transactional
    public ResponseEntity<LinkedHashMap<String, Object>> runActionOnItemDetail(@Parameter(description = ConstantsDoc.DOC_USED_ACTION_NAME, required = true) @RequestHeader() String actionName,
                                                                               @Parameter(description = ConstantsDoc.DOC_USED_CONTAINER_ID, required = true) @RequestHeader() String containerId,
                                                                               @Parameter(description = ConstantsDoc.PROCESS_ID, required = false) @RequestHeader(required = false, defaultValue = "") String processId,
                                                                               @Parameter(description = ConstantsDoc.DOC_USED_ITEM, required = true) @RequestBody() Object item) {
        return new ResponseEntity<>(service.runActionOnItemDetail(actionName, item, containerId, processId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_RUN_RULE}
     *
     * @param ruleDTO {@value ConstantsDoc#DOC_USED_RULE_DTO}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/run/rules/")
    @Operation(description = ConstantsSwagger.SWAGGER_RUN_RULE)
    @Transactional
    public ResponseEntity<Object> executeRule(@Parameter(description = ConstantsDoc.DOC_USED_RULE_DTO, required = true) @RequestBody() RuleDTO ruleDTO) {
        return new ResponseEntity<>(service.executeRule(ruleDTO), HttpStatus.OK);
    }

}
