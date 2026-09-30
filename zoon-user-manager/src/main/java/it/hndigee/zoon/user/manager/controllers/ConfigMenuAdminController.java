package it.hndigee.zoon.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.user.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.user.manager.model.ConfigMenuAdmin;
import it.hndigee.zoon.user.manager.model.dto.ConfigMenuAdminDTO;
import it.hndigee.zoon.user.manager.model.dto.ConfigMenuAdminResponseDTO;
import it.hndigee.zoon.user.manager.repository.ConfigMenuAdminRepository;
import it.hndigee.zoon.user.manager.services.ConfigMenuAdminService;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_CONFIG_MENU_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/admin/menu")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_CONFIG_MENU_ADMIN)
public class ConfigMenuAdminController extends SearchAbstractController<ConfigMenuAdmin, Long> {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository  {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service     {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public ConfigMenuAdminController(ConfigMenuAdminRepository repository, ConfigMenuAdminService service) {
        super(repository);
        this.service = service;

    }

    private final ConfigMenuAdminService service;

    /**
     * {@value ConstantsDoc#DOC_GET}
     *
     * @param id {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping("/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_CONFIG_MENU_ADMIN)
    @Transactional
    public ResponseEntity<ConfigMenuAdmin> getConfigMenuAdminByPK(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id) {
        ConfigMenuAdmin objectBean = super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_CONFIG_MENU_ADMIN)
    @Transactional
    public ResponseEntity<ConfigMenuAdmin> createConfigMenuAdmin(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() ConfigMenuAdminDTO objectDTO) {
        return new ResponseEntity<>(service.saveConfigMenuAdmin(null, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param id        {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_CONFIG_MENU_ADMIN)
    @Transactional
    public ResponseEntity<ConfigMenuAdmin> updateConfigMenuAdmin(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody ConfigMenuAdminDTO objectDTO) {
        return new ResponseEntity<>(service.saveConfigMenuAdmin(this.getConfigMenuAdminByPK(id).getBody(), objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping("/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_CONFIG_MENU_ADMIN)
    @Transactional
    public ResponseEntity<Boolean> updateConfigMenuAdmin(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(service.deleteConfigMenuAdmin(this.getConfigMenuAdminByPK(id).getBody()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param orderBy {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type    {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/search/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_CONFIG_MENU_ADMIN)
    public ResponseEntity<List<ConfigMenuAdmin>> findConfigMenuAdminByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                              @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                              @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>(super.findByFilters(orderBy, type, search, ConfigMenuAdmin.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/user/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_CONFIG_MENU_ADMIN)
    public ResponseEntity<List<ConfigMenuAdminResponseDTO>> findConfigMenuAdminByUser() {
        return new ResponseEntity<>(service.getMenuByUserInfo(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_PIN_MENU}
     *
     * @param id    {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping("/user/pin/")
    @Operation(description = ConstantsDoc.METHOD_PIN_MENU)
    @Transactional
    public ResponseEntity<Boolean> pinMenu(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @RequestHeader() String id) {
        return new ResponseEntity<>(service.pinMenu(Long.valueOf(id)), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param id    {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping("/user/unpin/")
    @Operation(description = ConstantsDoc.METHOD_UNPIN_MENU)
    @Transactional
    public ResponseEntity<Boolean> unpinMenu(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @RequestHeader() String id) {
        return new ResponseEntity<>(service.unpinMenu(Long.valueOf(id)), HttpStatus.OK);
    }
}
