package it.hndigee.zoon.log.manager.services;

import it.hndigee.zoon.log.manager.model.MyLogSystem;
import it.hndigee.zoon.log.manager.model.dto.MyLogSystemDTO;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_DOC}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public interface MyLogSystemService {

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return MyLogSystem
     */
    MyLogSystem saveLog(MyLogSystemDTO objectDTO);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY_ID_DATA_ASSOCIATED}
     *
     * @param idDataAssociated {@value ConstantsDoc#DOC_FIELD_ID_DATA_ASSOCIATED}
     * @return Boolean
     */
    Boolean deleteLogByIdDataAssociated(String idDataAssociated);

}