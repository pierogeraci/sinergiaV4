package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.Entity;
import it.csa.sinergia.entity.model.dto.ColumnActiveDTO;
import it.csa.sinergia.entity.utils.ConstantsDoc;

import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_ISERVICE_ENTITY}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface EntityService {

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param idOwner    {@value ConstantsDoc#DOC_FIELD_ID_OWNER}
     * @return Entity
     */
    Entity getEntityByNameAndIdOwner(String entityType, Long idOwner);
    Entity getEntityByItemIdAndIdOwner(String itemId, Long idOwner);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param entityType {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param idOwner    {@value ConstantsDoc#DOC_FIELD_ID_OWNER}
     * @return List
     */
    List<String> getAssetAssociatedEntity(String entityType, Long idOwner);

    /**
     * {@value ConstantsDoc#DOC_FIND_BY_FILTERS}
     *
     * @param entityType          {@value ConstantsDoc#DOC_USED_ENTITY_TYPE}
     * @param columnActiveDTOList {@value ConstantsDoc#DOC_USED_COLUMN_ACTIVE_DTO_LIST}
     * @return Entity
     */
    Entity getEntityByNameAndIdOwnerForUserProfile(String entityType, List<ColumnActiveDTO> columnActiveDTOList);

    Boolean deleteEntity(Entity objectBean);

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY}
     *
     * @param idOwner  {@value ConstantsDoc#DOC_FIELD_ID_OWNER}
     * @param sinergiaType {@value ConstantsDoc#DOC_USED_ENTITY_ZOON_TYPE}
     * @return Boolean
     */
    Boolean deleteEntityByOwnerAndSinergiaType(Long idOwner, String sinergiaType);

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return Entity
     */
    Entity saveEntity(Entity objectBean);

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITIES_CUSTOM_DEFINITION}
     *
     * @return Object
     */
    Object getEntitiesCustomList();

    /**
     * {@value ConstantsDoc#DOC_GET_ENTITIES_PROFILE_CUSTOM_DEFINITION}
     *
     * @return Object
     */
    Object getEntitiesCustomListForProfile();

    Object getSearchableEntitiesForProfile();

    /** Entità destinazione proponibili nella ricerca per referenza (decise dall'engine per il profilo). */
    Object getReferenceSearchEntitiesForProfile();

}
