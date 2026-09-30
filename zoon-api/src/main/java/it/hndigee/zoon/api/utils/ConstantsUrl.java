package it.hndigee.zoon.api.utils;

import it.hndigee.zoon.api.config.ConfigUrlProperties;
import it.hndigee.zoon.zoon_utils.utils.BaseConstantsUrl;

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
        public final static Core PASSWORD_CHANGE = new Core("authenticate/password/change/");
        public final static Core GET_ENTITIES = new Core("jcr/entities/users/profiles/");
        public final static Core GET_ENTITIES_CONFIG = new Core("jcr/entities/users/profiles/config/");
        public final static Core GET_CONFIG_WIDGET = new Core("jcr/entities/config/widgets/");
        public final static Core GET_PROFILE_LIST = new Core("users/profiles/");
        public final static Core GET_PROFILE_CURRENTLY_USED = new Core("users/profiles/currentlyUsed/");
        public final static Core SET_PROFILE_CURRENTLY_USED = new Core("users/profiles/currentlyUsed/");
        public final static Core POST_QUERY = new Core("jcr/entities/users/profiles/search/paged/");
        public final static Core DELETE_QUERY = new Core("jcr/entities/users/profiles/search/paged/");
        public final static Core GET_QUERY_PAGE = new Core("jcr/entities/users/profiles/search/paged/");
        public final static Core COUNT_QUERY = new Core("jcr/entities/users/profiles/search/paged/");
        public final static Core GET_ITEM_BY_JCR_UUID = new Core("jcr/entities/users/profiles/items/");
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
        public final static Core ADD_COLLABORATORS = new Core("jcr/entities/items/collaborators/");
        public final static Core DELETE_COLLABORATORS = new Core("jcr/entities/items/collaborators/");
        public final static Core EXECUTE_RULE = new Core("jcr/entities/rules/");
        public final static Core COUNT_UNREAD_NOTIFICATION = new Core("users/profiles/notifications/unreads/count/");
        public final static Core GET_NOTIFICATION_PAGED = new Core("users/profiles/notifications/paged/");
        public final static Core READ_NOTIFICATION = new Core("users/profiles/notifications/reads/");
        public final static Core READ_ALL_NOTIFICATION = new Core("users/profiles/notifications/reads/all/");

    }
}
