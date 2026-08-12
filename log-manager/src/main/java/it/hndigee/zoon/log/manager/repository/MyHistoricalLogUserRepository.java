package it.hndigee.zoon.log.manager.repository;

import it.hndigee.zoon.log.manager.model.MyHistoricalLogUser;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_HISTORICAL_LOG_USER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public interface MyHistoricalLogUserRepository extends BaseAbstractRepository<MyHistoricalLogUser, Long> {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param idDataAssociated {@value ConstantsDoc#DOC_FIELD_ID_DATA_ASSOCIATED}
     * @return List
     */
    List<MyHistoricalLogUser> getAllByIdDataAssociatedEquals(String idDataAssociated);

}