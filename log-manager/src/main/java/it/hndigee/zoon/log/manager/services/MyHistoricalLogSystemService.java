package it.hndigee.zoon.log.manager.services;

import it.hndigee.zoon.log.manager.model.ConfigLog;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_DOC}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public interface MyHistoricalLogSystemService {

    /**
     * {@value ConstantsDoc#DOC_HISTORICIZES}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     */
    void historicizesLog(ConfigLog objectBean);

}