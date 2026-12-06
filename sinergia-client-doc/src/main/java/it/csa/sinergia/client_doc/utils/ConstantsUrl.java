package it.csa.sinergia.client_doc.utils;

import it.csa.sinergia.client_doc.config.ConfigUrlProperties;
import it.csa.sinergia.utils.utils.BaseConstantsUrl;

public class ConstantsUrl {

    public static class Core extends BaseConstantsUrl {

        private Core(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return ApplicationContextUtils.getApplicationContext().getBean(ConfigUrlProperties.class).getCore();
        }

        public final static Core LOGIN_BY_CREDENTIALS = new Core("authenticate/login/");
        public final static Core LOGIN_BY_TOKEN = new Core("authenticate/login/token/");
        public final static Core LOGOUT_BY_CREDENTIALS = new Core("authenticate/logout/");
        public final static Core LOGOUT_BY_TOKEN = new Core("authenticate/logout/token/");
        public final static Core PASSWORD_RECOVERY_REQUEST = new Core("authenticate/password/recovery/request/");
        public final static Core PASSWORD_RECOVERY = new Core("authenticate/password/recovery/");
        public final static Core PASSWORD_CHANGE = new Core("authenticate/password/change/");
        public final static Core PASSWORD_EXPIRED = new Core("authenticate/password/expired/");
        public final static Core PASSWORD_REGEX_INFO = new Core("authenticate/password/regex/info/");
        public final static Core GET_APP = new Core("app/client/");
        public final static Core UPDATE_APP = new Core("app/client/");
        public final static Core UPDATE_APP_LAST_OPEN = new Core("app/client/last/open/");
        public final static Core GET_ALL_TAGS = new Core("jcr/entities/users/profiles/tags/all/");
        public final static Core POST_TAG = new Core("jcr/entities/users/profiles/tags/");
        public final static Core DELETE_TAG = new Core("jcr/entities/users/profiles/tags/");
        public final static Core GET_ENTITIES = new Core("jcr/entities/users/profiles/");
        public final static Core GET_SEARCHABLE_ENTITIES = new Core("jcr/entities/users/profiles/searchable/");
        public final static Core GET_REFERENCE_SEARCH_ENTITIES = new Core("jcr/entities/users/profiles/reference-search/");
        public final static Core GET_ENTITIES_CONFIG = new Core("jcr/entities/users/profiles/config/");
        public final static Core GET_PROFILE_LIST = new Core("users/profiles/");
        public final static Core GET_PROFILE_CURRENTLY_USED = new Core("users/profiles/currentlyUsed/");
        public final static Core SET_PROFILE_CURRENTLY_USED = new Core("users/profiles/currentlyUsed/");
        public final static Core UPDATE_USER_AVATAR = new Core("users/avatar/");
        public final static Core GET_NOTE = new Core("notes/");
        public final static Core POST_NOTE = new Core("notes/");
        public final static Core PUT_NOTE = new Core("notes/");
        public final static Core DELETE_NOTE = new Core("notes/");
        public final static Core NOTE_SEARCH_ITEMS = new Core("notes/items/search/paged/");
        public final static Core NOTE_PIN = new Core("notes/pin/");
        public final static Core NOTE_UNPIN = new Core("notes/unpin/");
        public final static Core GET_ALL_NOTE = new Core("notes/search/paged/");
        public final static Core COUNT_ALL_NOTE = new Core("notes/search/count/");
        public final static Core GET_USER_PROFILE_HISTORY_PAGED = new Core("users/profiles/histories/paged/");
        public final static Core GET_NOTIFICATION_PAGED = new Core("users/profiles/notifications/paged/");
        public final static Core READ_NOTIFICATION = new Core("users/profiles/notifications/reads/");
        public final static Core UNREAD_NOTIFICATION = new Core("users/profiles/notifications/unreads/");
        public final static Core READ_ALL_NOTIFICATION = new Core("users/profiles/notifications/reads/all/");
        public final static Core COUNT_UNREAD_NOTIFICATION = new Core("users/profiles/notifications/unreads/count/");
        public final static Core GET_CHART_TODOLIST = new Core("jcr/entities/users/profiles/todolist/");
        public final static Core GET_CHART_TODOLIST_OTHERS = new Core("jcr/entities/users/profiles/todolist/others/");
        public final static Core PUT_CONFIG_VISIBLE_COLUMN = new Core("config/users/profiles/entities/properties/");
        public final static Core POST_QUERY = new Core("jcr/entities/users/profiles/search/paged/");
        public final static Core GET_HIERARCHY_ROOTS = new Core("jcr/entities/users/profiles/items/hierarchy/roots/{entityName}");
        public final static Core GET_HIERARCHY_CHILDREN = new Core("jcr/entities/users/profiles/items/hierarchy/children/{parentId}");
        public final static Core GET_HIERARCHY_SUBTREE = new Core("jcr/entities/users/profiles/items/hierarchy/subtree/{nodeId}");
        public final static Core GET_HIERARCHY_BREADCRUMB = new Core("jcr/entities/users/profiles/items/hierarchy/breadcrumb/{itemId}");
        public final static Core GET_HIERARCHY_CREATION_OPTIONS = new Core("jcr/entities/users/profiles/items/hierarchy/creationOptions/{parentId}");
        public final static Core GET_HIERARCHY_CONTENT_TYPES = new Core("jcr/entities/users/profiles/items/hierarchy/contentTypes/{parentId}");
        public final static Core GET_HIERARCHY_CHILD_COUNTS = new Core("jcr/entities/users/profiles/items/hierarchy/childCounts");
        public final static Core GET_HIERARCHY_CHILDREN_PAGE = new Core("jcr/entities/users/profiles/items/hierarchy/childrenPage/{parentId}");
        public final static Core GET_HIERARCHY_ROOTS_PAGES = new Core("jcr/entities/users/profiles/items/hierarchy/rootsPages");
        public final static Core MOVE_HIERARCHY_ITEM = new Core("jcr/entities/users/profiles/items/hierarchy/move/{itemId}");
        public final static Core HIERARCHY_ITEM_LINKS = new Core("jcr/entities/users/profiles/items/hierarchy/links/{itemId}");
        public final static Core GET_HIERARCHY_LINKED_FOLDERS = new Core("jcr/entities/users/profiles/items/hierarchy/linkedFolders/{itemId}");
        public final static Core GET_LIST_ENTITY_ACTION = new Core("jcr/entities/actions/");
        public final static Core EXECUTE_ENTITY_ACTION = new Core("jcr/entities/actions/execute/");
        public final static Core EXECUTE_ITEM_MULTI_ACTION = new Core("jcr/entities/users/profiles/actions/");
        public final static Core GET_ITEM_BY_ID = new Core("jcr/entities/users/profiles/items/");
        public final static Core GET_NEW_ITEM = new Core("jcr/entities/users/profiles/items/{entityType}/new/");
        public final static Core GET_ASSET_VERSIONS = new Core("jcr/entities/users/profiles/items/versions/");
        public final static Core EXECUTE_ITEM_ACTION = new Core("jcr/entities/users/profiles/items/actions/");
        public final static Core GET_ALL_ITEM_TAGS = new Core("jcr/entities/users/profiles/items/tags/all/");
        public final static Core ASSOCIATE_ITEM_TAG = new Core("jcr/entities/users/profiles/items/tags/");
        public final static Core CREATE_ITEM_TAG = new Core("jcr/entities/users/profiles/items/tags/");
        public final static Core DELETE_ITEM_TAG = new Core("jcr/entities/users/profiles/items/tags/");
        public final static Core GET_WORKFLOW_IMAGE = new Core("jcr/entities/users/profiles/items/workflow/");
        public final static Core SEARCH_ITEM_HISTORY = new Core("jcr/entities/users/profiles/items/histories/");
        public final static Core GET_ITEM_NOTE_AND_ATTACHMENT = new Core("jcr/entities/users/profiles/items/notesAttachs/all/");
        public final static Core POST_ITEM_NOTE = new Core("jcr/entities/users/profiles/items/notes/");
        public final static Core PUT_ITEM_NOTE = new Core("jcr/entities/users/profiles/items/notes/");
        public final static Core DELETE_ITEM_NOTE = new Core("jcr/entities/users/profiles/items/notes/");
        public final static Core POST_ATTACHMENT = new Core("jcr/entities/users/profiles/items/attachs/");
        public final static Core DELETE_ATTACHMENT = new Core("jcr/entities/users/profiles/items/attachs/");
        public final static Core REFERENCE_SEARCH_PAGED = new Core("jcr/entities/users/profiles/items/reference/search/");
        public final static Core GET_AVAILABLE_VALUES = new Core("jcr/entities/users/profiles/items/properties/available/values/");
        public final static Core GET_ALL_ITEM_ASSET = new Core("jcr/entities/users/profiles/items/assets/all/");
        public final static Core UPLOAD_TEMPORARY_FILE = new Core("jcr/entities/users/profiles/items/assets/upload/");
        public final static Core PRINCIPAL_ASSET = new Core("jcr/entities/users/profiles/items/assets/principal/");
        public final static Core LOCK_ASSET = new Core("jcr/entities/users/profiles/items/assets/lock/");
        public final static Core UNlOCK_ASSET = new Core("jcr/entities/users/profiles/items/assets/unlock/");
        public final static Core DOWNLOAD_ASSET = new Core("jcr/entities/users/profiles/items/files/download/");
        public final static Core DOWNLOAD_MULTI_ASSET = new Core("jcr/entities/users/profiles/items/files/download/multi/");
        public final static Core DELETE_ITEM_ASSET = new Core("jcr/entities/users/profiles/items/assets/");
        public final static Core DELETE_ITEM_ASSET_MULTI = new Core("jcr/entities/users/profiles/items/assets/multi/");
        public final static Core ASSET_RESTORE_VERSION = new Core("jcr/entities/users/profiles/items/assets/restore/version/");
        public final static Core ASSET_UPDATE_VERSION = new Core("jcr/entities/users/profiles/items/assets/update/version/");
        public final static Core ASSET_DELETE_VERSION = new Core("jcr/entities/users/profiles/items/assets/version/");
        public final static Core GET_ITEM_RELATED = new Core("jcr/entities/users/profiles/items/relatedItems/");
        public final static Core ITEM_ADD_FAVORITE = new Core("jcr/entities/users/profiles/items/favorites/");
        public final static Core ITEM_REMOVE_FAVORITE = new Core("jcr/entities/users/profiles/items/favorites/");
        public final static Core GET_COLLABORATORS = new Core("jcr/entities/items/collaborators/");
        public final static Core GET_COLLABORATOR_PROFILES = new Core("jcr/entities/items/collaborators/profiles/");
        public final static Core ADD_COLLABORATORS = new Core("jcr/entities/items/collaborators/");
        public final static Core DELETE_COLLABORATORS = new Core("jcr/entities/items/collaborators/");
        public final static Core EXECUTE_RULE = new Core("jcr/entities/rules/");
        public final static Core PUT_USER_LANGUAGE = new Core("config/users/languages/");
        public final static Core UPDATE_USER_CONFIG_NOTIFICATION = new Core("config/users/notifications/");
        public final static Core GET_USER_CONFIG = new Core("config/users/");
        public final static Core GET_ORGANIZATION_LOGO = new Core("config/organization/logo/");
        public final static Core GET_CONFIG_FILTER_ACTIVE = new Core("config/researches/filters/");
        public final static Core GET_CONFIG_WIDGET = new Core("jcr/entities/config/widgets/");
    }
}
