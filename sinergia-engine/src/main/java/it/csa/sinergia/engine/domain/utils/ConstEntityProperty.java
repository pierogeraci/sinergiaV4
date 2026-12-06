package it.csa.sinergia.engine.domain.utils;

public class ConstEntityProperty {
    public static final String PROPERTY_ITEM_ID = "itemId";
    public static final String PROPERTY_FAVORITE = "favorite";
    public static final String PROPERTY_HAS_COLLABORATOR = "hasCollaborator";
    public static final String PROPERTY_IS_COLLABORATOR = "isCollaborator";
    public static final String PROPERTY_MATCHING_SEARCH = "matchingSearch";
    public static final String PROPERTY_CONTAINER_ID = "containerId";
    public static final String PROPERTY_ENTITY_NAME = "entityName";
    public static final String PROPERTY_ENTITY_LABEL_MULTILINGUAL = "entityLabelMultilingual";
    public static final String PROPERTY_REPR = "repr";
    public static final String PROPERTY_ROLE_ID = "roleId";
    public static final String PROPERTY_GROUP_ID = "groupId";
    public static final String PROPERTY_TITLE = "title";
    public static final String PROPERTY_DESCRIPTION = "description";
    public static final String PROPERTY_STRUCTURED_ID = "structuredId";
    public static final String ASSET = "asset";
    public static final String PROPERTY_ZOON_FILE_ASSET = "sinergiaFileAsset";
    public static final String PROPERTY_ASSET_LIST = "assetList";
    public static final String PROPERTY_OWNER = "owner";
    public static final String PROPERTY_ZOON_ASSET_VERSION = "sinergiaAssetVersion";
    public static final String ENTITY_COLOR = "entityColor";
    public static final String ACTION_NAME_MULTILINGUAL = "actionNameMultilingual";
    public static final String STATE_MULTILINGUAL = "stateMultilingual";
    public static final String PROPERTY_NAME = "name";
    public static final String PROPERTY_LAST_MODIFIED = "lastModified";
    public static final String PROPERTY_PINNED = "pinned";
    public static final String PROPERTY_LAST_MODIFIED_BY = "lastModifiedBy";
    public static final String PROPERTY_ITEMS = "items";
    public static final String PROPERTY_CREATION_DATE = "creationDate";
    public static final String PROPERTY_MODIFICATION_DATE = "modificationDate";
    public static final String PROPERTY_ORIGINAL_FILE_NAME = "originalFilename";
    public static final String PROPERTY_FILE_SIZE_USER_FRIENDLY = "fileSizeUserFriendly";
    public static final String PROPERTY_FILE_EXTENSION = "fileExtension";
    public static final String PROPERTY_ITEM_COUNT = "itemCount";
    public static final String PROPERTY_WORKFLOW = "workflow";
    public static final String PROPERTY_WORKFLOW_PROPERTY_STATE = "state";
    public static final String PROPERTY_LABEL_MULTILINGUAL = "labelMultilingual";
    public static final String PROPERTY_COLOR = "color";
    public static final String PROPERTY_ICON = "icon";
    public static final String PROPERTY_DISABLED_IF = "disabledIf";
    public static final String PROPERTY_HIDDEN_IF = "hiddenIf";
    public static final String PROPERTY_POST_ACTION = "postAction";
    public static final String PROPERTY_PRE_ACTION = "preAction";
    public static final String PROPERTY_CONFIRMATION_MESSAGE = "confirmationMessage";
    public static final String PROPERTY_TASK_ID = "taskId";
    public static final String PROPERTY_INSTANCE_ID = "instanceId";
    public static final String PROPERTY_FILE_SIZE = "fileSize";
    public static final String PROPERTY_RESOURCES_MIMETYPE = "mimeType";
    public static final String PROPERTY_ENCODING = "encoding";
    public static final String PROPERTY_RESOURCES_ID = "resources_id";
    public static final String PROPERTY_EXTERNAL_LINK = "externalLink";
    public static final String ID_ORGANIZATION = "idOrganization";
    public static final String USERNAME = "username";
    public static final String EMAIL_ADDRESS = "emailAddress";
    public static final String ENTITY_TYPE = "entityType";
    public static final String ENTITY_ID = "entityId";
    public static final String ZOON_NOTE = "sinergiaNote";
    public static final String NOTE = "note";
    public static final String ENTITY = "entity";
    public static final String INSTANCES = "Instances";
    public static final String ZOON_ENTITY_MODEL_ID = "sinergiaEntityModelId";
    public static final String PROPERTY_LOCKED = "locked";
    public static final String PROPERTY_LOCK_OWNER_PROFILE_ID = "lockOwnerProfileId";
    public static final String RESOURCES = "resources";
    public static final String ZOON_ATTACHMENT = "sinergiaAttachment";
    public static final String ZOON_ATTACHMENT_LABEL = "Zoon Attachment";
    public static final String CREATOR_USER = "creatorUser";
    public static final String ZOON_NOTE_LABEL = "Zoon Note";
    public static final String PROPERTY_TEXT = "text";
    public static final String DATA = "data.";
    public static final String TAG = "tag";
    public static final String TAGGED_ENTITY = "taggedEntity";
    public static final String ADDING_DATE = "addingDate";
    public static final String PROPERTY_ENTRIES = "entries";
    public static final String PROFILE_ENTITY_NAME = "profile";
    public static final String WIDGET = "widget";
    public static final String MY_ITEMS = "myItems";
    public static final String ASSIGNEE = "taskSummary.actualOwner";
    public static final String PROFILE = "profile";

    /** Virtual filter field name: general free-text expanded per-entity to searchable string properties. */
    public static final String VIRTUAL_FIELD_GENERAL_SEARCH = "sinergiaGeneralSearch";

    /**
     * Virtual filter field name for TAG search.
     * When present in a SearchCriteria, ItemService queries the tagInstances collection
     * for tags whose name contains the value, then restricts items to those linked item IDs.
     */
    public static final String VIRTUAL_FIELD_TAG_SEARCH = "sinergiaTagSearch";

    /**
     * Virtual filter field name for ASSET/file search.
     * When present in a SearchCriteria, ItemService expands the value into CONTAINS filters
     * against the entity's structured-property string fields (file names, extensions, etc.)
     * rather than all searchable properties.
     */
    public static final String VIRTUAL_FIELD_ASSET_SEARCH = "sinergiaAssetSearch";

    /**
     * Campo di filtro virtuale per il contenuto di una cartella (gerarchia a cartelle).
     * Quando è presente in una SearchCriteria, {@code ItemService} lo traduce in un filtro
     * {@code EQ} su {@link #FIELD_ZOON_PARENT_ID} e allarga la ricerca a tutte le entità
     * candidate della gerarchia: il contenuto di una cartella è cross-entità (dentro un
     * Archivio possono stare Fascicoli e Documenti), quindi la sola entità sfogliata non
     * basta. Il valore è l'id esadecimale del nodo padre; un valore non risolvibile fa
     * fallire la ricerca invece di restituire l'intero elenco.
     */
    public static final String VIRTUAL_FIELD_PARENT_SEARCH = "sinergiaParentSearch";

    /**
     * Campi di primo livello (non sotto {@code data.}) della gerarchia a cartelle.
     * Sono campi reali dell'{@code ItemDocument} (Fase 1), non virtuali: un filtro
     * {@code EQ} su {@link #FIELD_ZOON_ANCESTORS} sfrutta la semantica MongoDB "il valore
     * è contenuto nell'array" per selezionare l'intero sottoalbero in una sola query.
     */
    /**
     * Campo di filtro virtuale per l'ambito "cartelle" della ricerca (non della pagina Cartelle).
     * A differenza di {@link #VIRTUAL_FIELD_PARENT_SEARCH} non sostituisce l'elenco entità: restringe
     * ogni entità richiesta agli item contenuti nelle cartelle indicate, direttamente o in tutto il
     * sottoalbero. Valore: mappa {@code {folderIds: [id esadecimali], includeSubfolders: boolean}}.
     * Qualunque valore non valido, o una cartella non visibile al chiamante, fa fallire la ricerca.
     */
    public static final String VIRTUAL_FIELD_FOLDER_SCOPE = "sinergiaFolderScope";

    /**
     * Filtro virtuale della ricerca per referenza: restringe ogni entità richiesta agli item che
     * referenziano almeno un'istanza visibile dell'entità destinazione che soddisfa i criteri.
     * Valore: {@code {entityName: nome destinazione, criteria: [filtri sui campi della destinazione]}};
     * criteri vuoti = qualsiasi istanza visibile. Valori non validi fanno fallire la ricerca.
     */
    public static final String VIRTUAL_FIELD_REFERENCE_SEARCH = "sinergiaReferenceSearch";

    /** Massimo numero di cartelle per richiesta di conteggio figli in blocco. */
    public static final int HIERARCHY_CHILD_COUNTS_MAX_PARENTS = 500;
    /** Entità cartella massime per una richiesta di radici in blocco. */
    public static final int HIERARCHY_ROOTS_MAX_ENTITIES = 500;

    public static final String FIELD_ZOON_PARENT_ID = "sinergiaParentId";
    public static final String FIELD_ZOON_ANCESTORS = "sinergiaAncestors";
    public static final String FIELD_ZOON_LINKED_FOLDER_IDS = "sinergiaLinkedFolderIds";

}
