package it.hndigee.zoon.user.manager.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.user.manager.aop.annotations.TrackTime;
import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.dto.UpdateUserDTO;
import it.hndigee.zoon.user.manager.repository.UserRepository;
import it.hndigee.zoon.user.manager.services.UserService;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import it.hndigee.zoon.zoon_utils.model.FileDTO;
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
 * {@value ConstantsDoc#CLASS_USER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/users")
@Tag(name = ConstantsDoc.CLASS_USER)
public class UserManagerController extends SearchAbstractController<User, Long> {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param service    {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public UserManagerController(UserRepository repository, UserService service) {
        super(repository);
        this.service = service;
    }

    private final UserService service;

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_PK}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_USER)
    public ResponseEntity<User> saveUser(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @RequestBody() UpdateUserDTO objectDTO) {
        return new ResponseEntity<>(service.save(RequestContext.getContext().getFrameworkServerConfig().getIdOrganization(), new Timestamp(new Date().getTime()).toString(), objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param jcrUUID {@value ConstantsDoc#DOC_USED_DELETE_ID}
     * @return ResponseEntity
     */
    @TrackTime
    @DeleteMapping(value = "/")
    @Operation(description = ConstantsSwagger.SWAGGER_DELETE_USER)
    public ResponseEntity<Boolean> deleteUser(@Parameter(description = ConstantsDoc.DOC_USED_DELETE_ID) @RequestHeader() String jcrUUID) {
        return new ResponseEntity<>(service.delete(jcrUUID, RequestContext.getContext().getFrameworkServerConfig().getIdOrganization()), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SET_USER_AVATAR}
     *
     * @param fileDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PutMapping(value = "/avatar/")
    @Operation(description = ConstantsDoc.METHOD_SET_USER_AVATAR)
    @Transactional
    public ResponseEntity<User> saveAvatar(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody() FileDTO fileDTO) {
        return new ResponseEntity<>(service.saveAvatar(fileDTO), HttpStatus.OK);
    }


}
