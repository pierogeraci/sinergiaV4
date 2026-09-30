package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface AdminService {

    /**
     * {@value ConstantsDoc#METHOD_GET_ADMIN_MENU}
     *
     * @return Object
     */
    Object getMenuAdmin();

    /**
     * {@value ConstantsDoc#DOC_GET_ROLES}
     *
     * @return Object
     */
    Object getRoles();

    /**
     * {@value ConstantsDoc#METHOD_PIN_MENU}
     *
     * @param id    {@value ConstantsDoc#FIELD_ID_MENU}
     * @return Object
     */
    Object pinMenu(String id);

    /**
     * {@value ConstantsDoc#METHOD_UNPIN_MENU}
     *
     * @param id    {@value ConstantsDoc#FIELD_ID_MENU}
     * @return Object
     */
    Object unpinMenu(String id);
}
