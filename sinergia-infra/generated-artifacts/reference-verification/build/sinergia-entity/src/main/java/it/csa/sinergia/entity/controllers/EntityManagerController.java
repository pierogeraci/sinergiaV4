package it.csa.sinergia.entity.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.entity.aop.annotations.TrackTime;
import it.csa.sinergia.entity.model.Entity;
import it.csa.sinergia.entity.model.dto.ColumnActiveDTO;
import it.csa.sinergia.entity.repository.EntityRepository;
import it.csa.sinergia.entity.services.EntityService;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsParameters;
import it.csa.sinergia.entity.utils.ConstantsSwagger;
import it.csa.sinergia.utils.exceptions.NotFoundException;
import it.csa.sinergia.utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_ENTITY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/entities")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_ENTITY)
public class EntityManagerController extends SearchAbstractController<Entity, Long> {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository    {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param entityService {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public EntityManagerController(EntityRepository repository, EntityService entityService) {
        super(repository);
        this.repository = repository;
        this.entityService = entityService;
    }

    private final EntityService entityService;

    private final EntityRepository repository;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/{id}")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ENTITY)
    public ResponseEntity<Entity> getByPK(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @PathVariable(ConstantsParameters.ID) Long id) {
        Entity objectBean = (Entity) super.findByPK(id);
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/jcrName/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ENTITY)
    public ResponseEntity<Entity> getByJcrNameAndIdOwner(@Parameter(description = ConstantsDoc.DOC_USED_ID_ENTITY, required = true) @RequestHeader() String entityType) {
        Entity objectBean = repository.getByNameEqualsAndIdOwnerEquals(entityType, RequestContext.getContext().getFrameworkServerConfig().getIdOrganization());
        if (objectBean != null) {
            return new ResponseEntity<>(objectBean, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param idOwner {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param jcrNome {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/asset/jcrName/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ENTITY)
    public ResponseEntity<List<String>> getAssetAssociatedEntity(@Parameter(description = ConstantsDoc.DOC_FIELD_ID_OWNER, required = true) @RequestHeader() String idOwner,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_ID_ENTITY, required = true) @RequestHeader() String jcrNome) {
        List<String> assetList = entityService.getAssetAssociatedEntity(jcrNome, Long.valueOf(idOwner));
        if (assetList != null) {
            return new ResponseEntity<>(assetList, HttpStatus.OK);
        } else {
            throw new NotFoundException();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITY_BY_NAME_AND_ID_OWNER_FOR_USER_PROFILE}
     *
     * @param entityType             {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param columnActiveDTOList {@value ConstantsDoc#DOC_USED_COLUMN_ACTIVE_DTO_LIST}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/jcrName/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ENTITY_BY_NAME_AND_ID_OWNER_FOR_USER_PROFILE)
    public ResponseEntity<Entity> getByJcrNameAndIdOwnerForUserProfile(@Parameter(description = ConstantsDoc.DOC_USED_ID_ENTITY, required = true) @RequestHeader() String entityType,
                                                                       @Parameter(description = ConstantsDoc.DOC_USED_COLUMN_ACTIVE_DTO_LIST, required = true) @RequestBody() List<ColumnActiveDTO> columnActiveDTOList) {
        return new ResponseEntity<>(entityService.getEntityByNameAndIdOwnerForUserProfile(entityType, columnActiveDTOList), HttpStatus.OK);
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
    @GetMapping(value = "/search/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_ENTITY)
    public ResponseEntity<List<Entity>> findEntityByFilters(@Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                            @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                            @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((List<Entity>) super.findByFilters(orderBy, type, search, Entity.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS_PAGED}
     *
     * @param limit   {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset  {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type    {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search  {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return Page
     */
    @TrackTime
    @SuppressWarnings("unchecked")
    @GetMapping(value = "/search/paged/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEARCH_PAGED_ENTITY)
    public ResponseEntity<Page<Entity>> findPagedEntityByFilters(@Parameter(description = ConstantsDoc.DOC_USED_LIMIT) @RequestHeader(required = false) Integer limit,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_OFFSET) @RequestHeader(required = false) Integer offset,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_ORDER_BY) @RequestHeader(required = false) String orderBy,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_TYPE_ORDER) @RequestHeader(required = false) String type,
                                                                 @Parameter(description = ConstantsDoc.DOC_USED_FILTERS) @RequestHeader(required = false) String search) {
        return new ResponseEntity<>((Page<Entity>) super.findPaged(limit, offset, orderBy, type, search, Entity.class), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITIES_CUSTOM_DEFINITION}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/custom/definition/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ENTITIES_CUSTOM_DEFINITION)
    public ResponseEntity<Object> getEntitiesCustomDefinition() {
        return new ResponseEntity<>(entityService.getEntitiesCustomList(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITIES_PROFILE_CUSTOM_DEFINITION}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @GetMapping(value = "/profiles/custom/definition/")
    @Operation(description = ConstantsSwagger.SWAGGER_GET_ENTITIES_PROFILE_CUSTOM_DEFINITION)
    public ResponseEntity<Object> getEntitiesCustomDefinitionForProfile() {
        return new ResponseEntity<>(entityService.getEntitiesCustomListForProfile(), HttpStatus.OK);
    }

    @TrackTime
    @GetMapping(value = "/searchable/")
    @Operation(description = "Recupera le entità ricercabili autorizzate per il profilo")
    public ResponseEntity<Object> getSearchableEntitiesForProfile() {
        return new ResponseEntity<>(entityService.getSearchableEntitiesForProfile(), HttpStatus.OK);
    }

    @TrackTime
    @GetMapping(value = "/reference-search/")
    @Operation(description = "Recupera le entità destinazione della ricerca per referenza autorizzate per il profilo")
    public ResponseEntity<Object> getReferenceSearchEntitiesForProfile() {
        return new ResponseEntity<>(entityService.getReferenceSearchEntitiesForProfile(), HttpStatus.OK);
    }
}
