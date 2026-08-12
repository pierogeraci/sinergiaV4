package it.hndigee.zoon.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.core.aop.annotations.TrackTime;
import it.hndigee.zoon.core.services.AdminService;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.core.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/admin")
@Tag(name = ConstantsDoc.CLASS_ADMIN)
public class AdminController {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param adminService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    private final AdminService adminService;

    /**
     * {@value ConstantsDoc#METHOD_GET_ADMIN_MENU}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/menu/")
    @Operation(description = ConstantsDoc.METHOD_GET_ADMIN_MENU)
    @Transactional
    public ResponseEntity<Object> getMenu() {
        return new ResponseEntity<>(adminService.getMenuAdmin(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ROLES}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/roles/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ROLE_DEFINITION_LIST)
    @Transactional
    public ResponseEntity<Object> getRoles() {
        return new ResponseEntity<>(adminService.getRoles(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PIN_MENU}
     *
     * @param id    {@value ConstantsDoc#FIELD_ID_MENU}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping("/menu/pin/")
    @Operation(description = ConstantsDoc.METHOD_PIN_MENU)
    @Transactional
    public ResponseEntity<Object> pinMenu(@Parameter(description = ConstantsDoc.FIELD_ID_MENU, required = true) @RequestHeader() String id) {
        return new ResponseEntity<>(adminService.pinMenu(id), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_UNPIN_MENU}
     *
     * @param id    {@value ConstantsDoc#FIELD_ID_MENU}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping("/menu/unpin/")
    @Operation(description = ConstantsDoc.METHOD_UNPIN_MENU)
    @Transactional
    public ResponseEntity<Object> unpinMenu(@Parameter(description = ConstantsDoc.FIELD_ID_MENU, required = true) @RequestHeader() String id) {
        return new ResponseEntity<>(adminService.unpinMenu(id), HttpStatus.OK);
    }
}
