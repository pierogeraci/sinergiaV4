package it.csa.sinergia.log.manager.repository;

import it.csa.sinergia.log.manager.model.MyLogSystem;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.QueryHints;

import javax.persistence.LockModeType;
import javax.persistence.QueryHint;
import java.time.LocalDateTime;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_LOG_SYSTEM}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public interface MyLogSystemRepository extends BaseAbstractRepository<MyLogSystem, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idDataAssociated {@value ConstantsDoc#DOC_FIELD_ID_DATA_ASSOCIATED}
     * @return List
     */
    List<MyLogSystem> getAllByIdDataAssociatedEquals(String idDataAssociated);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param system       {@value ConstantsDoc#DOC_USED_SYSTEM}
     * @param idOwner      {@value ConstantsDoc#DOC_USED_ID_OWNER}
     * @param creationDate {@value ConstantsDoc#DOC_USED_CREATION_DATE}
     * @return List
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "javax.persistence.lock.timeout", value = "1000")})
    List<MyLogSystem> getAllBySystemEqualsAndIdOwnerEqualsAndCreationDateIsLessThanEqual(String system, Long idOwner, LocalDateTime creationDate);

}