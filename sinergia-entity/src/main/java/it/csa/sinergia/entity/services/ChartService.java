package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_CHART}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ChartService {

    /**
     * {@value ConstantsDoc#DOC_GET_CHART_PROFILE}
     *
     * @return List
     */
    Object getUserProfileToDoChart();

    /**
     * {@value ConstantsDoc#DOC_GET_CHART_OTHER_PEOPLE}
     *
     * @return Object
     */
    Object getUserProfileToDoOthersChart();
}
