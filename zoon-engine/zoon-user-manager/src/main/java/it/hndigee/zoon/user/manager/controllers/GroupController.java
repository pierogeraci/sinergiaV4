package it.hndigee.zoon.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.user.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.user.manager.model.Group;
import it.hndigee.zoon.user.manager.model.dto.UpdateGroupDTO;
import it.hndigee.zoon.user.manager.services.GroupService;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.sql.Timestamp;
import java.util.Date;

/**
 * {@value ConstantsDoc#CLASS_GROUP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/groups")
@Tag(name = ConstantsDoc.CLASS_GROUP)
public class GroupController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service    {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public GroupController(GroupService service) {
        this.service = service;
    }

    private final GroupService service;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_GROUP)
    @Transactional
    public ResponseEntity<Group> saveGroup(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() UpdateGroupDTO objectDTO) {
        return new ResponseEntity<>(service.save(RequestContext.getContext().getFrameworkServerConfig().getIdOrganization(), new Timestamp(new Date().getTime()).toString(), objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param jcrUUID        {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_GROUP)
    @Transactional
    public ResponseEntity<Boolean> deleteGroup(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.delete(jcrUUID, RequestContext.getContext().getFrameworkServerConfig().getIdOrganization()), HttpStatus.OK);
    }

}
