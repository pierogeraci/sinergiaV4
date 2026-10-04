package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.jcr.framework.JcrEntityDTO;
import it.csa.sinergia.entity.utils.ConstantsDoc;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY_CONFIG_SYNC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface SyncService {

    /**
     * {@value ConstantsDoc#DOC_SYNC_CONFIG_ENTITY}
     *
     *
     * @param activeSyncOrganization {@value ConstantsDoc#DOC_USED_SYNC_ORGANIZATION_ENTITY}
     * @param activeSyncWidgets      {@value ConstantsDoc#DOC_USED_SYNC_WIDGET_ENTITY}
     * @param activeSyncEntity       {@value ConstantsDoc#DOC_USED_SYNC_CLIENT_ENTITY}
     * @return LinkedHashMap
     */
    LinkedHashMap<String, Boolean> syncJcrEntity(Boolean activeSyncOrganization, Boolean activeSyncWidgets, Boolean activeSyncEntity);

    JcrEntityDTO syncSinergiaEntityCustom(Map<String, Object> objectDTO);

    Boolean
    deleteEntityCustom(String entityType, String entityId);
}
