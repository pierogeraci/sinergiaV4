package it.csa.sinergia.core.utils;

import it.csa.sinergia.core.config.ConfigUrlProperties;
import it.csa.sinergia.utils.utils.BaseConstantsUrl;

public class ConstantsUrl {

    public static class UserManager extends BaseConstantsUrl {

        private UserManager(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return ApplicationContextUtils.getApplicationContext().getBean(ConfigUrlProperties.class).getUserManager();
        }

        public final static UserManager SYNC_ORGANIZATION = new UserManager("sync/");
        public final static UserManager SYNC_SAVE_USERS = new UserManager("users/");
        public final static UserManager SYNC_SAVE_PROFILES = new UserManager("users/profiles/");
        public final static UserManager SYNC_SAVE_GROUPS = new UserManager("groups/");
        public final static UserManager SYNC_SAVE_ROLES = new UserManager("roles/");
        public final static UserManager SYNC_SAVE_ROLE_DEFINITIONS = new UserManager("roleDefinitions/");
        public final static UserManager SYNC_SAVE_ROLE_DEFINITION_ADMIN = new UserManager("roleDefinitionAdmin/");
        public final static UserManager SYNC_DELETE_USERS = new UserManager("users/");
        public final static UserManager SYNC_DELETE_PROFILES = new UserManager("users/profiles/");
        public final static UserManager SYNC_DELETE_GROUPS = new UserManager("groups/");
        public final static UserManager SYNC_DELETE_ROLES = new UserManager("roles/");
        public final static UserManager SYNC_DELETE_ROLE_DEFINITIONS = new UserManager("roleDefinitions/");
        public final static UserManager SYNC_DELETE_ROLE_DEFINITION_ADMIN = new UserManager("roleDefinitionAdmin/");
        public final static UserManager GET_PROFILE_LIST = new UserManager("users/profiles/");
        public final static UserManager GET_PROFILE_CURRENTLY_USED = new UserManager("users/profiles/currentlyUsed/");
        public final static UserManager SET_PROFILE_CURRENTLY_USED = new UserManager("users/authenticate/profiles/currentlyUsed/{itemId}");
        public final static UserManager POST_ORGANIZATION_QUERY = new UserManager("organizations/search/paged/");
        public final static UserManager DELETE_ORGANIZATION_QUERY = new UserManager("organizations/search/paged/");
        public final static UserManager GET_ORGANIZATION_QUERY_NEXT_PAGE = new UserManager("organizations/search/paged/");
        public final static UserManager COUNT_ORGANIZATION_QUERY = new UserManager("organizations/search/count/");
        public final static UserManager POST_ORGANIZATION_ROLE_DEFINITION = new UserManager("organizations/roleDefinitions/");
        public final static UserManager PUT_ORGANIZATION_ROLE_DEFINITION = new UserManager("organizations/roleDefinitions/");
        public final static UserManager GET_ORGANIZATION_ROLE_DEFINITION = new UserManager("organizations/roleDefinitions/");
        public final static UserManager POST_ORGANIZATION_ROLE_DEFINITION_ADMIN = new UserManager("organizations/roleDefinitionAdmin/");
        public final static UserManager PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN = new UserManager("organizations/roleDefinitionAdmin/");
        public final static UserManager GET_ORGANIZATION_ROLE_DEFINITION_ADMIN = new UserManager("organizations/roleDefinitionAdmin/");
        public final static UserManager POST_ORGANIZATION_USER = new UserManager("organizations/user/");
        public final static UserManager PUT_ORGANIZATION_USER = new UserManager("organizations/user/");
        public final static UserManager GET_ORGANIZATION_USER = new UserManager("organizations/user/");
        public final static UserManager POST_ORGANIZATION_PROFILE = new UserManager("organizations/profile/");
        public final static UserManager PUT_ORGANIZATION_PROFILE = new UserManager("organizations/profile/");
        public final static UserManager GET_ORGANIZATION_PROFILE = new UserManager("organizations/profile/");
        public final static UserManager POST_ORGANIZATION_ROLE = new UserManager("organizations/role/");
        public final static UserManager PUT_ORGANIZATION_ROLE = new UserManager("organizations/role/");
        public final static UserManager GET_ORGANIZATION_ROLE = new UserManager("organizations/role/");
        public final static UserManager POST_ORGANIZATION_GROUP = new UserManager("organizations/group/");
        public final static UserManager PUT_ORGANIZATION_GROUP = new UserManager("organizations/group/");
        public final static UserManager GET_ORGANIZATION_GROUP = new UserManager("organizations/group/");
        public final static UserManager GET_ORGANIZATION_GROUP_CONTAINER = new UserManager("organizations/group/container/search/");
        public final static UserManager GET_ORGANIZATION_USER_ROLE_INFO = new UserManager("organizations/user/role/");
        public final static UserManager GET_ORGANIZATION_USER_ROLE_SEARCH = new UserManager("organizations/users/roles/search/");
        public final static UserManager GET_ORGANIZATION_SEARCH_WEAKREFERENCE = new UserManager("organizations/search/weakreference/");
        public final static UserManager GET_ORGANIZATION_SEARCH_ENTITY_TYPE = new UserManager("organizations/search/entityType/");
        public final static UserManager GET_USER_PASSWORD_EXPIRATION_DATE = new UserManager("organizations/user/password/expiration/date/");
        public final static UserManager PUT_ADMIN_USER_CHANGE_PASSWORD = new UserManager("organizations/user/password/");
        public final static UserManager DELETE_NOTIFICATION = new UserManager("users/profiles/notifications/{idUserProfileNotification}");
        public final static UserManager READ_NOTIFICATION = new UserManager("users/profiles/notifications/reads/{idUserProfileNotification}");
        public final static UserManager UNREAD_NOTIFICATION = new UserManager("users/profiles/notifications/unreads/{idUserProfileNotification}");
        public final static UserManager READ_ALL_NOTIFICATION = new UserManager("users/profiles/notifications/reads/all/");
        public final static UserManager POST_NOTIFICATION = new UserManager("users/profiles/notifications/");
        public final static UserManager GET_NOTIFICATION_PAGED = new UserManager("users/profiles/notifications/paged/");
        public final static UserManager COUNT_UNREAD_NOTIFICATIONS = new UserManager("users/profiles/notifications/unreads/count/");
        public final static UserManager LOGIN_BY_CREDENTIALS = new UserManager("users/authenticate/login/");
        public final static UserManager LOGIN_BY_TOKEN = new UserManager("users/authenticate/login/token/");
        public final static UserManager LOGOUT_BY_CREDENTIALS = new UserManager("users/authenticate/logout/");
        public final static UserManager LOGOUT_BY_TOKEN = new UserManager("users/authenticate/logout/token/");
        public final static UserManager PASSWORD_RECOVERY = new UserManager("users/authenticate/password/recovery/");
        public final static UserManager PASSWORD_RECOVERY_REQUEST = new UserManager("users/authenticate/password/recovery/request/");
        public final static UserManager PASSWORD_CHANGE = new UserManager("users/authenticate/password/change/");
        public final static UserManager PASSWORD_CHANGE_EXPIRED = new UserManager("users/authenticate/password/expired/");
        public final static UserManager GET_PASSWORD_REGEX_INFO = new UserManager("users/authenticate/password/regex/info/");
        public final static UserManager GET_AUTH_INFO = new UserManager("users/authenticate/info/");
        public final static UserManager VERIFY_TOKEN = new UserManager("users/authenticate/token/verify/");
        public final static UserManager SAVE_AVATAR = new UserManager("users/avatar/");
        public final static UserManager GET_ORGANIZATION_LOGO = new UserManager("organizations/{idOrganization}/logo/");
        public final static UserManager POST_ADMIN_APP = new UserManager("app/admin/");
        public final static UserManager PUT_ADMIN_APP = new UserManager("app/admin/");
        public final static UserManager GET_COUNT_APP = new UserManager("app/count/");
        public final static UserManager GET_COUNT_ORGANIZATION = new UserManager("organizations/count/");
        public final static UserManager GET_ADMIN_APP = new UserManager("app/admin/");
        public final static UserManager DELETE_ADMIN_APP = new UserManager("app/admin/");
        public final static UserManager UPDATE_LAST_OPEN_APP = new UserManager("app/client/last/open/");
        public final static UserManager GET_CLIENT_APP_ALL = new UserManager("app/client/");
        public final static UserManager UPDATE_CLIENT_APP = new UserManager("app/client/");
        public final static UserManager GET_ADMIN_APP_SEARCH_PAGED = new UserManager("app/admin/search/paged/");
        public final static UserManager SET_ENTITY_VISIBLE_COLUMN = new UserManager("users/profiles/entities/properties/");
        public final static UserManager GET_ENTITY_VISIBLE_COLUMN = new UserManager("users/profiles/entities/properties/");
        public final static UserManager GET_MENU_ADMIN = new UserManager("admin/menu/user/");
        public final static UserManager PIN_MENU_ADMIN = new UserManager("admin/menu/user/pin/");
        public final static UserManager UNPIN_MENU_ADMIN = new UserManager("admin/menu/user/unpin/");
        public final static UserManager GET_ADMIN_AVAILABLE_ROLES = new UserManager("roles/available/");
        public final static UserManager GET_ADMIN_ORGANIGRAMMA = new UserManager("organizations/organigramma/");
        public final static UserManager GET_ADMIN_HIERARCHY = new UserManager("organizations/hierarchy/");

    }

    public static class Entity extends BaseConstantsUrl {

        private Entity(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return ApplicationContextUtils.getApplicationContext().getBean(ConfigUrlProperties.class).getEntity();
        }

        public final static Entity SYNC_ENTITY = new Entity("sync/entities/config/");
        public final static Entity GET_NOTE_SEARCH_PAGED = new Entity("users/profiles/notes/search/paged/");
        public final static Entity GET_NOTE_SEARCH_COUNT = new Entity("users/profiles/notes/search/count/");
        public final static Entity POST_NOTE = new Entity("users/profiles/notes/");
        public final static Entity PUT_NOTE = new Entity("users/profiles/notes/");
        public final static Entity GET_NOTE = new Entity("users/profiles/notes/");
        public final static Entity DELETE_NOTE = new Entity("users/profiles/notes/");
        public final static Entity NOTE_PIN = new Entity("users/profiles/notes/pin/");
        public final static Entity NOTE_UNPIN = new Entity("users/profiles/notes/unpin/");
        public final static Entity GET_ITEM_BY_ID = new Entity("jcr/entities/items/");
        public final static Entity GET_NEW_ITEM = new Entity("jcr/entities/items/new/");
        public final static Entity GET_WORKFLOW_IMAGE = new Entity("jcr/entities/items/workflow/image/");
        public final static Entity GET_PROPERTIES_AVAILABLE_VALUES = new Entity("jcr/entities/items/properties/available/values/");
        public final static Entity GET_COLLABORATORS = new Entity("jcr/entities/items/collaborators/");
        public final static Entity GET_COLLABORATOR_PROFILES = new Entity("jcr/entities/items/collaborators/profiles/");
        public final static Entity ADD_COLLABORATORS = new Entity("jcr/entities/items/collaborators/");
        public final static Entity REMOVE_COLLABORATORS = new Entity("jcr/entities/items/collaborators/");
        public final static Entity ASSET_PRINCIPAL = new Entity("jcr/entities/users/profiles/items/assets/principal/");
        public final static Entity ASSET_LOCK = new Entity("jcr/entities/users/profiles/items/assets/lock/");
        public final static Entity ASSET_UNLOCK = new Entity("jcr/entities/users/profiles/items/assets/unlock/");
        public final static Entity GET_RELATED_ITEMS = new Entity("jcr/entities/items/relatedItems/");
        public final static Entity GET_HIERARCHY_ROOTS = new Entity("jcr/entities/items/hierarchy/roots/{entityName}");
        public final static Entity GET_HIERARCHY_CHILDREN = new Entity("jcr/entities/items/hierarchy/children/{parentId}");
        public final static Entity GET_HIERARCHY_SUBTREE = new Entity("jcr/entities/items/hierarchy/subtree/{nodeId}");
        public final static Entity GET_HIERARCHY_BREADCRUMB = new Entity("jcr/entities/items/hierarchy/breadcrumb/{itemId}");
        public final static Entity GET_HIERARCHY_CREATION_OPTIONS = new Entity("jcr/entities/items/hierarchy/creationOptions/{parentId}");
        public final static Entity GET_HIERARCHY_CONTENT_TYPES = new Entity("jcr/entities/items/hierarchy/contentTypes/{parentId}");
        public final static Entity GET_HIERARCHY_CHILD_COUNTS = new Entity("jcr/entities/items/hierarchy/childCounts");
        public final static Entity GET_HIERARCHY_CHILDREN_PAGE = new Entity("jcr/entities/items/hierarchy/childrenPage/{parentId}");
        public final static Entity GET_HIERARCHY_ROOTS_PAGES = new Entity("jcr/entities/items/hierarchy/rootsPages");
        public final static Entity MOVE_HIERARCHY_ITEM = new Entity("jcr/entities/items/hierarchy/move/{itemId}");
        public final static Entity HIERARCHY_ITEM_LINKS = new Entity("jcr/entities/items/hierarchy/links/{itemId}");
        public final static Entity GET_HIERARCHY_LINKED_FOLDERS = new Entity("jcr/entities/items/hierarchy/linkedFolders/{itemId}");
        public final static Entity ITEM_ADD_FAVORITE = new Entity("jcr/entities/items/favorite/");
        public final static Entity ITEM_REMOVE_FAVORITE = new Entity("jcr/entities/items/favorite/");
        public final static Entity EXECUTE_RULE = new Entity("jcr/entities/workflow/actions/run/rules/");
        public final static Entity GET_ITEM_ASSETS = new Entity("jcr/entities/users/profiles/items/assets/all/");
        public final static Entity UPDATE_ASSET_VERSION = new Entity("jcr/entities/users/profiles/items/assets/update/version/");
        public final static Entity RESTORE_ASSET_VERSION = new Entity("jcr/entities/users/profiles/items/assets/restore/version/");
        public final static Entity DELETE_ASSET_VERSION = new Entity("jcr/entities/users/profiles/items/assets/version/");
        public final static Entity GET_CHART_TODO = new Entity("jcr/users/profiles/entities/todolist/");
        public final static Entity GET_CHART_TODO_OTHERS = new Entity("jcr/users/profiles/entities/todolist/others/");
        public final static Entity UPLOAD_TEMPORARY_FILE = new Entity("jcr/entities/users/profiles/items/assets/upload/");
        public final static Entity DELETE_ITEM_ASSET = new Entity("jcr/entities/users/profiles/items/assets/");
        public final static Entity DELETE_ITEM_ASSET_MULTI = new Entity("jcr/entities/users/profiles/items/assets/multi/");
        public final static Entity DOWNLOAD_ASSET = new Entity("jcr/entities/items/files/download/");
        public final static Entity DOWNLOAD_ASSET_MULTI = new Entity("jcr/entities/items/files/download/multi/");
        public final static Entity EXECUTE_ACTION = new Entity("jcr/entities/workflow/actions/run/items/");
        public final static Entity EXECUTE_ACTION_MULTI = new Entity("jcr/entities/workflow/actions/run/");
        public final static Entity GET_ITEMS_NOTES_ATTACHMENTS = new Entity("jcr/entities/items/notesAndAttachments/");
        public final static Entity POST_ITEM_NOTE = new Entity("jcr/entities/items/notesAndAttachments/notes/");
        public final static Entity PUT_ITEM_NOTE = new Entity("jcr/entities/items/notesAndAttachments/notes/");
        public final static Entity DELETE_ITEM_NOTE = new Entity("jcr/entities/items/notesAndAttachments/notes/");
        public final static Entity POST_ITEM_ATTACHMENT = new Entity("jcr/entities/items/notesAndAttachments/attachments/");
        public final static Entity DELETE_ITEM_ATTACHMENT = new Entity("jcr/entities/items/notesAndAttachments/attachments/");
        public final static Entity GET_ITEM_TAG_ALL = new Entity("jcr/tags/users/profiles/items/");
        public final static Entity POST_ITEM_TAG = new Entity("jcr/tags/users/profiles/items/");
        public final static Entity ASSOCIATE_ITEM_TAG = new Entity("jcr/tags/users/profiles/items/");
        public final static Entity REMOVE_ITEM_TAG = new Entity("jcr/tags/users/profiles/items/");
        public final static Entity GET_TAG_ALL = new Entity("jcr/tags/users/");
        public final static Entity POST_TAG = new Entity("jcr/tags/users/");
        public final static Entity DELETE_TAG = new Entity("jcr/tags/users/");
        public final static Entity POST_QUERY = new Entity("jcr/entities/items/search/paged/");
        public final static Entity GET_ASSET_VERSIONS = new Entity("jcr/entities/items/items/versions/");
        public final static Entity GET_ENTITY_SEARCH = new Entity("entities/search/");
        public final static Entity GET_ENTITY_CUSTOM = new Entity("entities/custom/definition/");
        public final static Entity GET_ENTITY_PROFILE_CUSTOM = new Entity("entities/profiles/custom/definition/");
        public final static Entity GET_SEARCHABLE_ENTITIES_FOR_PROFILE = new Entity("entities/searchable/");
        public final static Entity GET_REFERENCE_SEARCH_ENTITIES_FOR_PROFILE = new Entity("entities/reference-search/");
        public final static Entity GET_NOTES_SEARCH_PAGED = new Entity("users/profiles/notes/items/search/paged/");
        public final static Entity GET_WEAKREFERENCE_SEARCH = new Entity("jcr/entities/items/search/weakreference/");
        public final static Entity GET_PUT_ENTITIES_CONFIG = new Entity("entities/jcrName/");
        public final static Entity GET_ENTITIES_CONFIG = new Entity("entities/jcrName/");
        public static final Entity GET_LIST_ENTITY_ACTION = new Entity("jcr/entities/items/entity/actions/");
        public static final Entity EXECUTE_ENTITY_ACTION = new Entity("jcr/entities/items/entity/actions/execute/");
    }

    public static class Engine extends BaseConstantsUrl {
        private Engine(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return ApplicationContextUtils.getApplicationContext().getBean(ConfigUrlProperties.class).getEngine();
        }

        public static final Engine HAS_EMBEDDED_ZOONDOC_CONTENT = new Engine("jcr/entities/asset-content/");
    }

    public static class Configurator extends BaseConstantsUrl {

        private Configurator(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return ApplicationContextUtils.getApplicationContext().getBean(ConfigUrlProperties.class).getConfigurator();
        }

        public final static Configurator GET_ORGANIZATION_CONFIG_MAIL = new Configurator("servers/email/{idOrganization}/config/");
        public final static Configurator GET_TEMPLATE_MAIL = new Configurator("templates/catalog/{idOrganization}/active/");
        public final static Configurator GET_FRAMEWORK_CONFIG_BY_ID_ORGANIZATION = new Configurator("servers/framework/{idOrganization}/config/");
        public final static Configurator GET_FRAMEWORK_CONFIG_BY_DOMAIN_URL = new Configurator("servers/framework/config/domainUrl/");
        public final static Configurator GET_ALL_FRAMEWORK_CONFIG = new Configurator("servers/framework/config/");
        public final static Configurator GET_CONFIG_FILTER_ACTIVE = new Configurator("filters/config/all/active/");
        public final static Configurator GET_USER_CONFIG = new Configurator("users/{idUser}/config/");
        public final static Configurator POST_USER_CONFIG = new Configurator("users/config/");
        public final static Configurator PUT_USER_CONFIG = new Configurator("users/config/{id}");
        public final static Configurator POST_TEMPLATE_ATTACHMENT = new Configurator("templates/catalog/attachments/");

    }

    public static class Communicator extends BaseConstantsUrl {

        private Communicator(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return ApplicationContextUtils.getApplicationContext().getBean(ConfigUrlProperties.class).getCommunicator();
        }

        public final static Communicator SEND_MAIL = new Communicator("mails/send/");

    }

    public static class LogManager extends BaseConstantsUrl {

        private LogManager(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return ApplicationContextUtils.getApplicationContext().getBean(ConfigUrlProperties.class).getLogManager();
        }

        public final static LogManager GET_ITEM_HISTORY = new LogManager("users/associated/{idDataAssociated}");
        public final static LogManager GET_USER_HISTORY = new LogManager("users/profiles/paged/");

    }
}
