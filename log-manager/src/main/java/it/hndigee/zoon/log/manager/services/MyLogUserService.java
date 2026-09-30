package it.hndigee.zoon.log.manager.services;

import it.hndigee.zoon.log.manager.model.MyLogUser;
import it.hndigee.zoon.log.manager.model.dto.MyLogUserDTO;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_DOC}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public interface MyLogUserService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return MyLogBean
     */
    MyLogUser saveLog(MyLogUserDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY_ID_DATA_ASSOCIATED}
     *
     * @param idDataAssociated {@value ConstantsDoc#DOC_FIELD_ID_DATA_ASSOCIATED}
     * @return Boolean
     */
    Boolean deleteLogByIdDataAssociated(String idDataAssociated);

}