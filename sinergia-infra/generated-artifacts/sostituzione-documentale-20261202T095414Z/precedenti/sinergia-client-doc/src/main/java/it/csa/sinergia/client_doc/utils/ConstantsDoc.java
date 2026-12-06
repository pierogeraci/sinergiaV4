package it.csa.sinergia.client_doc.utils;

import it.csa.sinergia.utils.utils.BaseConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_CONSTANTS_DOC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ConstantsDoc extends BaseConstantsDoc {

    //      Class
    String CLASS_APP = "App Management";
    String CLASS_AUTHENTICATION = "Application Access Management";
    String CLASS_NOTE = "Note Management";
    String CLASS_USER = "User Management";
    String CLASS_ITEM = "Item Management";
    String CLASS_ZOON_CONFIG = "Zoon Config Management";

    //      Field
    String FIELD_ENTITY_TYPE = "Attribute indicating the type of entity";
    String FIELD_ENTITY_TYPE_LIST = "Attribute indicating the list of entity types";
    String FIELD_PROPERTY_NAME = "Attribute indicating the name of the property";
    String FIELD_PROPERTY_NAME_LIST = "Attribute indicating the list of property names";
    String FIELD_ITEM_JCR_UUID = "Attribute indicating the itemId of the item";
    String FIELD_ITEM_JCR_UUID_LIST = "Attribute indicating the itemId list of the items";
    String FIELD_ATTACHMENT_JCR_UUID = "Attribute indicating the itemId of the attachment";
    String FIELD_ASSET_JCR_UUID = "Attribute indicating the itemId of the item";
    String FIELD_ASSET_JCR_UUID_LIST = "Attribute indicating the itemId list of the assets";
    String FIELD_CONTAINER_ID = "Attribute indicating the itemId of the container";
    String FIELD_TAG_JCR_UUID = "Attribute indicating the itemId of the tag";
    String FIELD_STRUCTURED_JCR_UUID = "Attribute indicating the itemId of record of structured property";
    String FIELD_NOTE_JCR_UUID = "Attribute indicating the itemId of the note";
    String FIELD_PROFILE_JCR_UUID = "Attribute indicating the itemId of the profile";
    String FIELD_PROFILE_JCR_UUID_LIST = "Attribute indicating the list of profiles";
    String FIELD_ACTION_NAME = "Attribute indicating the name of the action";
    String FIELD_DOMAIN_URL = "Domain URL currently in use and referring to a specific organization";
    String FIELD_EMAIL_ADDRESS = "Attribute indicating the email address";
    String FIELD_SEARCH_ID = "Identification attribute of searches";
    String FIELD_NOTE = "Attribute indicating the note";
    String FIELD_ORDER_BY = "Attribute to be used to sort the data";
    String FIELD_TYPE_ORDER = "Attribute indicating the type of data sorting (ASC / DESC)";
    String FIELD_FILTERS = "Attribute containing parameters to be used in searching for data";
    String FIELD_LIMIT = "Attribute of the maximum amount of data to locate";
    // TODO controllare significato e uso offset
    String FIELD_OFFSET = "Attribute of the page number of the data to be displayed";
    String FIELD_CODE_APP = "App identification code";
    String FIELD_ID_NOTIFICATION = "Identification attribute of notification";
    String FIELD_ASSET_VERSION = "Attribute indicating the asset version";
    String FIELD_JCR_UUID_ORIGIN = "Attribute that indicates the itemId of the starting Item in case of creation from lookup";
    String FIELD_TEXT_ORIGIN = "Attribute that indicates the text typed by the user in the field in case of creation from lookup";
    String FIELD_INCREASE_TYPE = "Attribute indicating the type of increment that the asset version must have (major / minor)";
    String FIELD_ACTIVE_NOTES = "Attribute that indicates whether the Notes are displayed";
    String FIELD_ACTIVE_ATTACHMENTS = "Attribute that indicates whether the Attachments are displayed";
    String FIELD_LANGUAGE = "Attribute indicating the language";
    String FIELD_NOTIFICATION_QUANTITY_MAX = "Attribute indicating the maximum amount of notifications to display";
    String FIELD_NOTIFICATION_QUANTITY_VALIDITY = "Attributo che indica la data massima di notifiche da visualizzare";
    String FIELD_GENERIC_OBJECT = "Generic object, ask for more information";
    String FIELD_TAG = "Attribute indicating the tag";
    String FIELD_COLLABORATOR_PERMISSION = "Attribute indicating the permissions given to the new collaborator of the Item";
    String FIELD_COLLABORATOR_NOTIFY = "Attribute indicating whether to send an email to the new collaborator";
    String FIELD_COLLABORATOR_TEXT = "Attribute indicating the text to be sent in the email to the new collaborator";
    String FIELD_TOKEN_RECOVERY = "Attribute indicating the token used for password recovery";
    String FIELD_CUSTOM_FILTERS = "Attribute indicating the custom filters used within Sinergia queries";

    //      Method
    String METHOD_GET_APPS_USER_PROFILES = "Retrieve the list of custom Apps based on the profile";
    String METHOD_LOGIN_BY_CREDENTIALS = "Login a user through their credentials";
    String METHOD_LOGIN_BY_TOKEN = "Login a user through their token";
    String METHOD_LOGOUT_BY_CREDENTIALS = "Logout a user through their credentials";
    String METHOD_LOGOUT_BY_TOKEN = "Logout a user through their token";
    String METHOD_GET_NOTE_BY_JCR_UUID = "Retrieve a note through its itemId";
    String METHOD_DELETE_NOTE_BY_JCR_UUID = "Delete a note through its itemId";
    String METHOD_POST_NOTE = "Create a note";
    String METHOD_PUT_NOTE = "Update a note through its itemId";
    String METHOD_SEARCH_PAGED_NOTE = "Perform a paged search for notes";
    String METHOD_COUNT_NOTE = "Counts the number of notes found";
    String METHOD_NOTE_SEARCH_ITEMS = "Search for Items that can be associated with the note";
    String METHOD_GET_ALL_USER_PROFILE_ACTIVE = "Retrieve the list of Active Profiles of the Authenticated User";
    String METHOD_GET_USER_PROFILE_USED = "Retrieve the profile Currently in Use by the Authenticated User";
    String METHOD_PUT_USER_PROFILE_USED = "Set the Profile Currently in Use by the Authenticated User";
    String METHOD_UPDATE_APP = "Update the identified app";
    String METHOD_UPDATE_LAST_OPEN_APP = "Update the last open app for Profile";
    String METHOD_GET_ALL_USER_TAG = "Retrieve all user tags";
    String METHOD_POST_USER_TAG = "Create a new tag for the user";
    String METHOD_DELETE_USER_TAG = "Delete a tag for the user";
    String METHOD_PUT_NOTIFICATION_READ = "Mark the identified notification as read";
    String METHOD_PUT_NOTIFICATION_UNREAD = "Mark the identified notification as unread";
    String METHOD_PUT_NOTIFICATION_READ_ALL = "Mark all notifications of the authenticated user profile as read";
    String METHOD_COUNT_ALL_UNREAD_NOTIFICATION = "Counts all unread notifications of the authenticated user profile";
    String METHOD_GET_NOTIFICATION_PAGED = "Retrieve the notification page list for the authenticated user profile";
    String METHOD_SET_USER_AVATAR = "Set up the Authenticated User Avatar";
    String METHOD_GET_USER_PROFILE_TO_DO_CHART = "Retrieve the data of the ToDo Chart of the Profile Currently in Use by the Authenticated User";
    String METHOD_GET_USER_PROFILE_TO_DO_OTHERS_CHART = "Retrieve the data of the ToDo Graph of the Colleagues of the Profile Currently in Use by the Authenticated User";
    String METHOD_GET_ENTITY_LIST = "Retrieve the list of entities visible to the authenticated user profile";
    String METHOD_GET_ENTITY_CONFIG = "Retrieve the configurations of the identified entities";
    String METHOD_GET_HISTORY_PROFILE_PAGED = "Retrieve the list of action history pages for the authenticated user";
    String METHOD_PUT_ENTITY_CONFIG_VISIBLE_COLUMN = "Update the list of columns visible from the authenticated user profile";
    String METHOD_POST_QUERY = "Perform a search on the items of the documentary";
    String METHOD_GET_NEXT_PAGE_QUERY = "Retrieve the next page of the previously performed search through its identifying attribute";
    String METHOD_COUNT_QUERY = "Retrieve the number of total items of the search previously performed through its identifying attribute";
    String METHOD_DELETE_QUERY = "Delete the search previously performed through its identifying attribute";
    String METHOD_EXECUTE_ITEM_ACTION = "Perform action on Item";
    String METHOD_EXECUTE_MULTI_ITEM_ACTION = "Perform multiple action on Items";
    String METHOD_GET_ITEM = "Retrieve the identified Item";
    String METHOD_GET_NEW_ITEM = "Retrieve the structure of a new Item";
    String METHOD_GET_ASSET_VERSION_LIST = "Retrieve the list of versions of an asset";
    String METHOD_GET_ITEM_TAG_LIST = "Retrieve the tag list of an Item";
    String METHOD_ASSOCIATE_ITEM_TAG = "Associate a tag with an Item";
    String METHOD_POST_ITEM_TAG = "Create a tag and associate it with an Item";
    String METHOD_REMOVE_ASSOCIATION_ITEM_TAG = "Remove association between tag and Item";
    String METHOD_GET_WORKFLOW_IMAGE = "Retrieve the workflow image of the identified Item";
    String METHOD_GET_ITEM_HISTORY_SEARCH = "Retrieve the history of actions performed for the identified Item";
    String METHOD_GET_ITEM_NOTE_AND_ATTACHMENT = "Retrieve the list of notes and attachments for the identified Item";
    String METHOD_POST_ITEM_NOTE = "Create a note and associate with the identified Item";
    String METHOD_PUT_ITEM_NOTE = "Update the identified note";
    String METHOD_REMOVE_ASSOCIATION_ITEM_NOTE = "Remove the association between the identified note and the identified Item";
    String METHOD_POST_ITEM_ATTACHMENT = "Create an attachment";
    String METHOD_DELETE_ITEM_ATTACHMENT = "Delete the identified attachment";
    String METHOD_GET_REFERENCE_SEARCH_PAGED = "Retrieves the paginated list of the Items that can be associated, such as weakreference, to the identified property";
    String METHOD_GET_AVAILABLE_VALUES = "Retrieves the list of values that can be associated with the identified property";
    String METHOD_ASSET_LOCK = "Lock the identified asset";
    String METHOD_ASSET_UNLOCK = "Unlock the identified asset";
    String METHOD_ASSET_DOWNLOAD = "Download the identified asset";
   String METHOD_ASSET_PREVIEW = "Retrieve the identified asset content for inline preview";
    String METHOD_ASSET_MULTI_DOWNLOAD = "Download all identified assets";
    String METHOD_DELETE_ASSET = "Delete the identified asset";
    String METHOD_DELETE_MULTI_ASSET = "Delete all identified assets";
    String METHOD_DELETE_ASSET_VERSION = "Delete the identified asset version";
    String METHOD_RESTORE_ASSET_VERSION = "Restore the identified asset version";
    String METHOD_UPDATE_ASSET_VERSION = "Update the version of the identified asset";
    String METHOD_GET_ALL_ITEM_ASSET = "Retrieve the list of assets associated with the identified Item";
    String METHOD_GET_RELATED_ITEMS = "Retrieve the list of items related to the identified Item";
    String METHOD_ADD_ITEM_FAVORITE = "Add the identified Item for the authenticated user";
    String METHOD_DELETE_ITEM_FAVORITE = "Remove the identified Item from favorites for the authenticated user";
    String METHOD_GET_ITEM_COLLABORATORS = "Retrieve the list of collaborators for the identified Item";
    String METHOD_ADD_ITEM_COLLABORATORS = "Add collaborators to the identified Item";
    String METHOD_DELETE_ITEM_COLLABORATOR = "Delete collaborator to the identified Item";
    String METHOD_EXECUTE_RULE = "Execute the identified rule";
    String METHOD_GET_ORGANIZATION_LOGO = "Retrieve the Organization logo";
    String METHOD_GET_CONFIG_FILTERS_ACTIVE = "Retrieve the Active Filters Configuration";
    String METHOD_GET_CONFIG_WIDGETS = "Retrieve the Workplace Widgets Configuration";
    String METHOD_UPDATE_USER_LANGUAGE_USED = "Update the language used for the authenticated user";
    String METHOD_UPDATE_USER_NOTIFICATIONS_CONFIG = "Update the notification settings for the authenticated user";
    String METHOD_REQUEST_RECOVERY_PASSWORD = "Submit a password recovery request";
    String METHOD_RECOVERY_PASSWORD = "Retrieve your password by sending an email containing a new temporary password";
    String METHOD_CHANGE_PASSWORD = "Change your password";
    String METHOD_CHANGE_EXPIRED_PASSWORD = "Change the expired password";
    String METHOD_GET_REGEX_PASSWORD_INFO = "Retrieve the necessary regex information for correct password population";
    String METHOD_GET_USER_PROFILE_CONFIG = "Retrieve application Configuration Data of the Profile Currently in Use by the Authenticated User";
    String METHOD_UPLOAD_TEMPORARY_FILE = "Load a temporary document into the framework";
    String METHOD_NOTE_ADD_PINNED = "Pin a note";
    String METHOD_NOTE_REMOVE_PINNED = "Unpin a note";
    String METHOD_GET_LIST_ENTITY_ACTIONS = "Retrieves the list of available entity actions";
    String METHOD_EXECUTE_ENTITY_ACTIONS = "Execute an entity action";
    String COLLECTION_NAME = "Attributo che indica la collectionName su cui operare";
    String PROCESS_ID = "Attributo che indica il processId";

    //      Other
}
