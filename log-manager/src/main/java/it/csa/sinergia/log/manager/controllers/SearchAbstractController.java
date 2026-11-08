package it.csa.sinergia.log.manager.controllers;

import cz.jirutka.rsql.parser.RSQLParser;
import cz.jirutka.rsql.parser.ast.Node;
import it.csa.sinergia.log.manager.aop.aspect.LogExecutionTime;
import it.csa.sinergia.log.manager.exceptions.PreconditionFailedException;
import it.csa.sinergia.log.manager.repository.BaseAbstractRepository;
import it.csa.sinergia.log.manager.search.rsql.CustomRsqlVisitor;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import it.csa.sinergia.log.manager.utils.ConstantsParameters;
import it.csa.sinergia.log.manager.utils.Utils;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.Serializable;
import java.util.List;
import java.util.Optional;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_ABSTRACT}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@SuppressWarnings("ALL")
@Data
@RestController
abstract class SearchAbstractController<T, ID extends Serializable> {

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    private BaseAbstractRepository<T, ID> repository;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public SearchAbstractController(BaseAbstractRepository<T, ID> repository) {
        this.repository = repository;
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_ALL}
     *
     * @return List
     */
    @LogExecutionTime
    @GetMapping(value = "/")
    public List<T> findAll() {
        return repository.findAll();
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param id {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @return ResponseEntity
     */
    @LogExecutionTime
    @GetMapping(value = "/{id}")
    public Object findByPK(@PathVariable("id") Long id) {
        Optional<T> oggettoOptional = repository.findById((ID) id);
        return oggettoOptional.orElse(null);
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param orderBy   {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type      {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param classType {@value ConstantsDoc#DOC_USED_CLASS_TYPE}
     * @return List
     */
    @LogExecutionTime
    @GetMapping(value = "/search")
    public List<T> findByFilters(@RequestParam(value = "orderBy", required = false) String orderBy,
                                 @RequestParam(value = "type", required = false) String type,
                                 @RequestParam(value = "search", required = false) String search,
                                 @RequestParam(value = "classType", required = false) Class<T> classType) {
        if (orderBy == null || orderBy.equalsIgnoreCase("")) {
            orderBy = "id";
        }
        if (type == null || type.equalsIgnoreCase("")) {
            type = ConstantsParameters.SEARCH_TYPE_ASC;
        }
        if (search == null || search.equalsIgnoreCase("")) {
            search = "id>0";
        }
        if (!Utils.isParametersValid(orderBy, type, classType)) {
            throw new PreconditionFailedException(HttpStatus.PRECONDITION_FAILED.value(), null);
        }
        Node rootNode = new RSQLParser().parse(search);
        Specification<T> spec = rootNode.accept(new CustomRsqlVisitor<>());
        if (type.equalsIgnoreCase(ConstantsParameters.SEARCH_TYPE_ASC)) {
            return repository.findAll(spec, Sort.by(orderBy).ascending());
        } else {
            return repository.findAll(spec, Sort.by(orderBy).descending());
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS_PAGED}
     *
     * @param limit     {@value ConstantsDoc#DOC_USED_LIMIT}
     * @param offset    {@value ConstantsDoc#DOC_USED_OFFSET}
     * @param orderBy   {@value ConstantsDoc#DOC_USED_ORDER_BY}
     * @param type      {@value ConstantsDoc#DOC_USED_TYPE_ORDER}
     * @param search    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param classType {@value ConstantsDoc#DOC_USED_CLASS_TYPE}
     * @return Page
     */
    @LogExecutionTime
    @GetMapping(value = "/search/paged")
    public Page<T> findPaged(@RequestParam(value = "limit", required = false) Integer limit,
                             @RequestParam(value = "offset", required = false) Integer offset,
                             @RequestParam(value = "orderBy", required = false) String orderBy,
                             @RequestParam(value = "type", required = false) String type,
                             @RequestParam(value = "search", required = false) String search,
                             @RequestParam(value = "classType", required = false) Class<T> classType) {
        if (limit == null) {
            limit = 50;
        }
        if (offset == null) {
            offset = 0;
        }
        if (orderBy == null || orderBy.equalsIgnoreCase("")) {
            orderBy = "id";
        }
        if (type == null || type.equalsIgnoreCase("")) {
            type = ConstantsParameters.SEARCH_TYPE_ASC;
        }
        if (search == null || search.equalsIgnoreCase("")) {
            search = "id>0";
        }
        if (!Utils.isParametersValid(limit, offset, orderBy, type, classType)) {
            throw new PreconditionFailedException(HttpStatus.PRECONDITION_FAILED.value(), null);
        }
        Node rootNode = new RSQLParser().parse(search);
        Specification<T> spec = rootNode.accept(new CustomRsqlVisitor<>());
        Pageable pageable;
        if (type.equalsIgnoreCase(ConstantsParameters.SEARCH_TYPE_ASC)) {
            pageable = PageRequest.of(offset, limit, Sort.by(orderBy).ascending());
        } else {
            pageable = PageRequest.of(offset, limit, Sort.by(orderBy).descending());
        }
        return repository.findAll(spec, pageable);
    }

}
