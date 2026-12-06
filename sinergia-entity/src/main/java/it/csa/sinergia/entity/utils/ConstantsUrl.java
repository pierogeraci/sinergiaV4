package it.csa.sinergia.entity.utils;

import it.csa.sinergia.utils.utils.BaseConstantsUrl;
import it.csa.sinergia.utils.utils.RequestContext;

public class ConstantsUrl {

    public static class Framework extends BaseConstantsUrl {

        private Framework(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return Utils.getJcrURLFromFrameworkConfig(RequestContext.getContext().getFrameworkServerConfig());
        }

        public final static Framework GET_ALL_ASSET = new Framework("/asset");
        public final static Framework DELETE_ASSET = new Framework("/contained");
        public final static Framework DELETE_ASSET_VERSION = new Framework("/item/asset/version");
        public final static Framework RESTORE_ASSET_VERSION = new Framework("/item/asset/version/restore");
        public final static Framework UPDATE_ASSET_VERSION = new Framework("/item/asset/version/new");
        public final static Framework UPLOAD_TEMPORARY_FILE = new Framework("/upload");
        public final static Framework PRINCIPAL_ASSET = new Framework("/item/asset/principal");
        public final static Framework LOCK_ASSET = new Framework("/item/asset/lock");
        public final static Framework UNLOCK_ASSET = new Framework("/item/asset/unlock");
        public final static Framework GET_CHART_TODO_LIST = new Framework("/myActionToDoChart");
        public final static Framework GET_CHART_TODO_LIST_OTHER = new Framework("/othersToDoChart");
        public final static Framework GET_ENTITIES_CUSTOM_LIST = new Framework("/entitiesCustomList");
        public final static Framework GET_ENTITIES_CUSTOM_LIST_FOR_PROFILE = new Framework("/entitiesCustomList/profile");
        public final static Framework GET_SEARCHABLE_ENTITIES_FOR_PROFILE = new Framework("/entities/searchable/profile");
        public final static Framework GET_REFERENCE_SEARCH_ENTITIES_FOR_PROFILE = new Framework("/entities/reference-search/profile");
        public final static Framework IS_ENTITY_CREATABLE = new Framework("/entity/creatable/{entityType}");
        public final static Framework GET_ITEM_FOR_LOG = new Framework("/entitiesForLog/{itemId}");
        public final static Framework GET_NOTES_AND_ATTACHMENTS = new Framework("/notesAndAttachments");
        public final static Framework POST_ITEM_NOTE = new Framework("/note");
        public final static Framework PUT_ITEM_NOTE = new Framework("/note");
        public final static Framework DELETE_ITEM_NOTE = new Framework("/note");
        public final static Framework POST_ITEM_ATTACHMENT = new Framework("/attachment");
        public final static Framework DELETE_ITEM_ATTACHMENT = new Framework("/attachment");
        public final static Framework GET_ALL_NOTES = new Framework("/notes/search/paged");
        public final static Framework COUNT_ALL_NOTES = new Framework("/notes/search/count");
        public final static Framework GET_NOTE = new Framework("/notes");
        public final static Framework POST_NOTE = new Framework("/notes");
        public final static Framework PUT_NOTE = new Framework("/notes");
        public final static Framework DELETE_NOTE = new Framework("/notes");
        public final static Framework NOTE_SEARCH_ITEMS = new Framework("/notes/items/search/paged");
        public final static Framework NOTE_PIN = new Framework("/notes/pin");
        public final static Framework NOTE_UNPIN = new Framework("/notes/unpin");
        public final static Framework EXECUTE_ACTION = new Framework("/item/execute/action");
        public final static Framework EXECUTE_ACTION_MULTI = new Framework("/item/execute/action/multi");
        public final static Framework EXECUTE_RULE = new Framework("/rules");
        public final static Framework GET_ITEM_BY_JCRUUID = new Framework("/entitiesCustom/{itemId}");
        public final static Framework GET_NEW_ITEM = new Framework("/entitiesCustom/new/{entityType}");
        public final static Framework GET_HIERARCHY_ROOTS = new Framework("/item/hierarchy/roots/{entityName}");
        public final static Framework GET_HIERARCHY_CHILDREN = new Framework("/item/hierarchy/children/{parentId}");
        public final static Framework GET_HIERARCHY_SUBTREE = new Framework("/item/hierarchy/subtree/{nodeId}");
        public final static Framework GET_HIERARCHY_BREADCRUMB = new Framework("/item/hierarchy/breadcrumb/{itemId}");
        public final static Framework GET_HIERARCHY_CREATION_OPTIONS = new Framework("/item/hierarchy/creationOptions/{parentId}");
        public final static Framework GET_HIERARCHY_CONTENT_TYPES = new Framework("/item/hierarchy/contentTypes/{parentId}");
        public final static Framework GET_HIERARCHY_CHILD_COUNTS = new Framework("/item/hierarchy/childCounts");
        public final static Framework GET_HIERARCHY_CHILDREN_PAGE = new Framework("/item/hierarchy/childrenPage/{parentId}");
        public final static Framework GET_HIERARCHY_ROOTS_PAGES = new Framework("/item/hierarchy/rootsPages");
        public final static Framework MOVE_HIERARCHY_ITEM = new Framework("/item/hierarchy/move/{itemId}");
        public final static Framework HIERARCHY_ITEM_LINKS = new Framework("/item/hierarchy/links/{itemId}");
        public final static Framework GET_HIERARCHY_LINKED_FOLDERS = new Framework("/item/hierarchy/linkedFolders/{itemId}");
        public final static Framework POST_QUERY = new Framework("/item/search/paged");
        public final static Framework GET_ASSET_VERSION = new Framework("/item/asset/versions");
        // I preferiti sono esposti dall'engine su /ws-impl/tag/favorite (TagAndFavoriteController),
        // non sulla radice: con "/favorite" ogni add/remove falliva con 404 → 500 lungo la catena
        // client → core → entity → engine e il box "Preferiti" della workplace restava sempre vuoto.
        public final static Framework ITEM_ADD_FAVORITE = new Framework("/tag/favorite");
        public final static Framework ITEM_REMOVE_FAVORITE = new Framework("/tag/favorite");
        public final static Framework SEARCH_WEAKREFERENCE = new Framework("/search/weakReference");
        public final static Framework GET_AVAILABLE_VALUES = new Framework("/item/properties/available/values");
        public final static Framework DOWNLOAD = new Framework("/download");
        public final static Framework DOWNLOAD_MULTI = new Framework("/downloadMultiFile");
        public final static Framework GET_RELATED_ITEMS = new Framework("/item/related");
        public final static Framework GET_COLLABORATOR = new Framework("/collaborator");
        public final static Framework GET_COLLABORATOR_PROFILES = new Framework("/collaborator/profiles");
        public final static Framework POST_COLLABORATOR = new Framework("/collaborator");
        public final static Framework DELETE_COLLABORATOR = new Framework("/collaborator");
        public final static Framework GET_ALL_TAGS = new Framework("/tag");
        public final static Framework POST_TAG = new Framework("/tag");
        public final static Framework DELETE_TAG = new Framework("/tag");
        public final static Framework GET_ALL_ITEM_TAGS = new Framework("/tag/item");
        public final static Framework ASSOCIATE_ITEM_TAG = new Framework("/tag/item");
        public final static Framework REMOVE_ITEM_TAG = new Framework("/tag/item");
        public final static Framework GET_TRANSLATIONS = new Framework("/translations");
        public final static Framework GET_ENTITY = new Framework("/entity-types/{entityType}");
        public final static Framework GET_CONTAINER_JCRUUID = new Framework("/entity/containerId/{entityType}");
        public final static Framework GET_ENTITY_PROPERTIES = new Framework("/entity-types/{entityType}/properties");
        public final static Framework GET_ENTITY_PROPERTY = new Framework("/entity-types/{entityType}/properties/{propertyName}");
        public final static Framework GET_ENTITY_STRUCTURED_PROPERTY_SUB_PROPERTIES = new Framework("/entity-types/{entityType}/structured-properties/{structuredPropertyName}/sub-properties");
        public final static Framework GET_ENTITY_STRUCTURED_PROPERTY_SUB_PROPERTY = new Framework("/entity-types/{entityType}/structured-properties/{structuredPropertyName}/sub-properties/{propertyName}");
        public final static Framework GET_LAYOUT = new Framework("/entity-types/{entityType}/layouts/{layoutName}");
        public final static Framework GET_CONTAINED_ENTITIES = new Framework("/entity-types/{entityType}/containedEntities");
        public final static Framework IS_ENTITY_VERSIONABLE = new Framework("/entity/asset/versionable");
        public final static Framework LOGIN = new Framework("/user/login");
        public final static Framework LOGOUT = new Framework("/user/logout");
        public final static Framework GET_WORKFLOW_IMAGE = new Framework("/workflow/image/{itemId}");
        public final static Framework GET_ENTITY_TYPE_DEFINITION_LIST = new Framework("/admin/entity/entityTypeDefinition");
        public final static Framework GET_ENTITY_TYPE_DEFINITION_BY_JCRUUID = new Framework("/admin/entity/entityTypeDefinition/{itemId}");
        public final static Framework PUT_ENTITY_TYPE_DEFINITION_BY_JCRUUID = new Framework("/admin/entity/entityTypeDefinition/{itemId}");
        public final static Framework GET_COUNT_ENTITY = new Framework("/entity/count");
        public final static Framework GET_COUNT_ITEM_DATE = new Framework("/item/count");
        public final static Framework GET_PROFILE_ITEM_DATE = new Framework("/profile/count");
        public final static Framework GET_LIST_ENTITY_ACTION = new Framework("/item/actions");
        public final static Framework EXECUTE_ENTITY_ACTION = new Framework("/item/actions/execute");
    }
}
