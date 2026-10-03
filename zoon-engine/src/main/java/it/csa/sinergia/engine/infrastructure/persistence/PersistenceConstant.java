package it.csa.sinergia.engine.infrastructure.persistence;

public interface PersistenceConstant {

    final String MASTER_DB_NAME = "SinergiaEngine";
    final String BUSINESS_CENTRAL_CONFIG_COLLECTION = "BusinessCentralServerConfig";
    final String KIE_SERVER_CONFIG_COLLECTION = "KieServerConfig";
    final String ZOON_PROPERTY_ASSOCIATION_CONFIG_COLLECTION= "AssociationConfig";
    final String ZOON_GROUP_COLLECTION = "GroupCollection";
    final String ZOON_ROLE_COLLECTION = "RoleCollection";
    final String ZOON_USER_COLLECTION = "UserCollection";
    final String ZOON_PROFILE_COLLECTION = "ProfileCollection";
    final String USERNAME_NOT_FOUND_LABEL = "anonymous";
    final String LABEL_FIELD = "label";
    final String SEARCHABLE_FIELD = "searchable";
    final String PROFILE_ROLES_FIELD = "profile-roles";
    final String APPLICATION_ROLE_KEY_FIELD = "applicationRoleKey";
    final String APPLICATION_ROLE_NAME_FIELD = "applicationRoleName";
    final String ASSOCIATED_GROUP_ID_FIELD = "associatedGroupId";
    final String ASSOCIATED_GROUP_NAME_FIELD = "associatedGroupName";
    final String TASK_SUMMARY_COLLECTION_NAME = "TaskSummaryDocument";

    final String ENABLED_FIELD = "enabled";
    final String LAST_MODIFIED_AUTHOR_FIELD = "lastModifiedAuthor";
    final String LAST_MODIFIED_DATE_FIELD = "lastModifiedDate";
    final String CREATOR_FIELD = "creator";
    final String CREATION_DATE_FIELD = "creationDate";

    static final String MONGODB_FILE_COLLECTION = "fs.files";
    static final String MONGODB_CHUNKS_COLLECTION = "fs.chunks";





}
