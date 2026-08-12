package it.hndigee.zoon.user.manager.utils;

import it.hndigee.zoon.zoon_utils.utils.BaseConstantsUrl;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;

public class ConstantsUrl {

    public static class Framework extends BaseConstantsUrl {

        private Framework(String value) {
            super(value);
        }

        @Override
        public String getBaseUrl() {
            return Utils.getJcrURLFromFrameworkConfig(RequestContext.getContext().getFrameworkServerConfig());
        }

        public final static Framework LOGIN = new Framework("/user/login");
        public final static Framework LOGOUT = new Framework("/user/logout");
        public final static Framework RESET_PASSWORD = new Framework("/user/resetPassword");
        public final static Framework GET_REGEX_PASSWORD = new Framework("/auth/users/password/regex/info");
        public final static Framework CHANGE_PASSWORD_EXPIRED = new Framework("/auth/users/password/expired");
        public final static Framework CHANGE_PASSWORD = new Framework("/auth/users/password");
        public final static Framework CHECK_CREDENTIALS = new Framework("/check/credentials");
        public final static Framework GET_AUTH_INFO = new Framework("/auth/info");
        public final static Framework GET_AUTH_INFO2 = new Framework("/auth/info2");
        public final static Framework COUNT_QUERY = new Framework("/admin/organization/search/count");
        public final static Framework GET_ROLE_DEFINITION = new Framework("/admin/organization/roleDefinitions");
        public final static Framework POST_ROLE_DEFINITION = new Framework("/admin/organization/roleDefinitions");
        public final static Framework PUT_ROLE_DEFINITION = new Framework("/admin/organization/roleDefinitions");
        public final static Framework GET_USER = new Framework("/admin/organization/user");
        public final static Framework POST_USER = new Framework("/admin/organization/user");
        public final static Framework PUT_USER = new Framework("/admin/organization/user");
        public final static Framework GET_PROFILE = new Framework("/admin/organization/profile");
        public final static Framework POST_PROFILE = new Framework("/admin/organization/profile");
        public final static Framework PUT_PROFILE = new Framework("/admin/organization/profile");
        public final static Framework GET_ROLE = new Framework("/admin/organization/role");
        public final static Framework POST_ROLE = new Framework("/admin/organization/role");
        public final static Framework PUT_ROLE = new Framework("/admin/organization/role");
        public final static Framework GET_GROUP = new Framework("/admin/organization/group");
        public final static Framework POST_GROUP = new Framework("/admin/organization/group");
        public final static Framework PUT_GROUP = new Framework("/admin/organization/group");
        public final static Framework GET_ROLE_DEFINITION_ADMIN = new Framework("/admin/organization/roleDefinitionAdmin");
        public final static Framework POST_ROLE_DEFINITION_ADMIN = new Framework("/admin/organization/roleDefinitionAdmin");
        public final static Framework PUT_ROLE_DEFINITION_ADMIN = new Framework("/admin/organization/roleDefinitionAdmin");
        public final static Framework GET_ORGANIGRAMMA = new Framework("/admin/organization/organigramma");
        public final static Framework CHANGE_USER_PASSWORD = new Framework("/admin/organization/user/password");
        public final static Framework GET_USER_PASSWORD_EXPIRATION_DATE = new Framework("/admin/organization/user/password/expiration/date");
        public final static Framework GET_ORGANIZATION_SEARCH_ROLES = new Framework("/admin/organization/users/roles/search");
        public final static Framework GET_ORGANIZATION_USER_ROLES = new Framework("/admin/organization/user/role");
        public final static Framework GET_GROUP_CONTAINER = new Framework("/admin/organization/group/container/search");
        public final static Framework GET_WEAKREFERENCE_ENTITY_TYPE = new Framework("/admin/organization/search/entityType");
        public final static Framework SET_CURRENT_PROFILE = new Framework("/auth/profiles");
        public final static Framework GET_USER_FOR_SYNC = new Framework("/auth/users/sync");
        public final static Framework GET_PROFILES_FOR_SYNC = new Framework("/auth/profiles/sync");
        public final static Framework GET_ROLES_FOR_SYNC = new Framework("/auth/roles/sync");
        public final static Framework GET_ROLE_DEFINITIONS_FOR_SYNC = new Framework("/auth/roleDefinitions/sync");
        public final static Framework GET_ROLE_DEFINITION_ADMIN_FOR_SYNC = new Framework("/auth/roleDefinitionAdmin/sync");
        public final static Framework GET_GROUP_FOR_SYNC = new Framework("/auth/groups/sync");
        public final static Framework GET_USER_PROFILES = new Framework("/auth/users/profiles");
        public final static Framework VERIFY_JCR_TOKEN = new Framework("/user/logged_in");
        public final static Framework GET_ROLES_INFO = new Framework("/auth/roles/info");
        public final static Framework GET_ROLE_DEFINITIONS_INFO = new Framework("/auth/roleDefinitions/info");
        public final static Framework GET_ROLE_DEFINITION_ADMIN_INFO = new Framework("/auth/roleDefinitionAdmin/info");
        public final static Framework GET_GROUP_PREVIEW = new Framework("/admin/organization/group/preview/{jcrUUID}");
        public final static Framework GET_PROFILE_PREVIEW = new Framework("/admin/organization/profile/preview/{jcrUUID}");
        public final static Framework GET_ROLE_PREVIEW = new Framework("/admin/organization/role/preview/{jcrUUID}");
        public final static Framework GET_COUNT_ORGANIZATION = new Framework("/admin/organization/count");
        public final static Framework GET_USER_PASSWORD_DEVELOP_EXPIRATION_DATE = new Framework("/admin/organization/user/passwordDevelop/expiration/date");
        public final static Framework CHANGE_DEVELOPER_PASSWORD = new Framework("/admin/organization/developer/password");
    }
}
