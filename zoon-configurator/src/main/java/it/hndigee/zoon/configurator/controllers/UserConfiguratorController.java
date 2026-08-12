package it.hndigee.zoon.configurator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.configurator.aop.annotations.TrackTime;
import it.hndigee.zoon.configurator.model.UserConfig;
import it.hndigee.zoon.configurator.model.dto.UserConfigDTO;
import it.hndigee.zoon.configurator.repository.UserConfigRepository;
import it.hndigee.zoon.configurator.services.UserConfigService;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsParameters;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_USER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/users")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_USER_CONFIG)
public class UserConfiguratorController extends SearchAbstractController<UserConfig, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param userConfigRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param userConfigService    {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public UserConfiguratorController(UserConfigRepository userConfigRepository, UserConfigService userConfigService) {
        super(userConfigRepository);
        this.repository = userConfigRepository;
        this.userConfigService = userConfigService;
    }

    private final UserConfigRepository repository;

    private final UserConfigService userConfigService;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/config/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_USER_CONFIG)
    @Transactional
    public ResponseEntity<UserConfig> createUserConfig(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() UserConfigDTO objectDTO) {
        return new ResponseEntity<>(userConfigService.saveUserConfig(null, objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_UPDATE}
     *
     * @param id        {@value ConstantsDoc#DOC_USED_UPDATE_ID}
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping("/config/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_UPDATE_USER_CONFIG)
    @Transactional
    public ResponseEntity<UserConfig> updateUserConfig(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_ID, required = true) @PathVariable() Long id,
                                                       @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA) @Valid @RequestBody UserConfigDTO objectDTO) {
        return new ResponseEntity<>(userConfigService.saveUserConfig(this.getUserConfigByPK(id).getBody(), objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/config/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_USER_CONFIG)
    public ResponseEntity<UserConfig> getUserConfigByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable() Long id) {
        UserConfig objectBean = (UserConfig) super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param idUser {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{idUser}/config/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_USER_CONFIG)
    public ResponseEntity<UserConfig> getUserConfigByIdUser(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.IDUSER) Long idUser) {
        UserConfig objectBean = repository.getUserConfigByIdUserEquals(idUser);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param id {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/config/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_USER_CONFIG)
    @Transactional
    public ResponseEntity<Boolean> deleteUserConfigByPK(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID, required = true) @PathVariable() Long id) {
        return new ResponseEntity<>(userConfigService.deleteUserConfig(this.getUserConfigByPK(id).getBody()), HttpStatus.OK);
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
    @SuppressWarnings("unchecked")
    @GetMapping(value = "/config/search/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_USER_CONFIG)
    public ResponseEntity<List<UserConfig>> findUserConfigsByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                     @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                     @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<UserConfig>) super.findByFilters(orderBy, type, search, UserConfig.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS_PAGED}
     *
     * @param limit   {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset  {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type    {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @SuppressWarnings("unchecked")
    @GetMapping(value = "/config/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_USER_CONFIG)
    public ResponseEntity<Page<UserConfig>> findUserConfigsPagedByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                          @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                          @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                          @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                          @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<UserConfig>) super.findPaged(limit, offset, orderBy, type, search, UserConfig.class), HttpStatus.OK);
    }

}
