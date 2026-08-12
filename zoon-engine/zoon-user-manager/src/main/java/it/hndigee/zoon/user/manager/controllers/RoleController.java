package it.hndigee.zoon.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.user.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.user.manager.model.Role;
import it.hndigee.zoon.user.manager.model.dto.UpdateRoleDTO;
import it.hndigee.zoon.user.manager.services.RoleService;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.sql.Timestamp;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_ROLE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/roles")
@Tag(name = ConstantsDoc.CLASS_ROLE)
public class RoleController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service    {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public RoleController(RoleService service) {
        this.service = service;
    }

    private final RoleService service;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param objectDTO      {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_ROLE)
    public ResponseEntity<Role> saveRole(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @RequestBody() UpdateRoleDTO objectDTO) {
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
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_ROLE)
    public ResponseEntity<Boolean> deleteRole(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.delete(jcrUUID, RequestContext.getContext().getFrameworkServerConfig().getIdOrganization()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param token {@value ConstantsDoc#DOC_USED_TOKEN}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/available/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ROLE)
    public ResponseEntity<List<LinkedHashMap<String, Object>>> getAvailableRole(@Parameter(description = ConstantsDoc.DOC_USED_TOKEN, required = true) @RequestHeader() String token) {
        return new ResponseEntity<>(service.getAvailableRole(token), HttpStatus.OK);
    }

}
