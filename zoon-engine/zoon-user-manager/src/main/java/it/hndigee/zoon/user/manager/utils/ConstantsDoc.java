package it.hndigee.zoon.user.manager.utils;

import it.hndigee.zoon.zoon_utils.utils.BaseConstantsDoc;

/**
 * {@value ConstantsDoc#CLASS_CONSTANTS_DOC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public interface ConstantsDoc extends BaseConstantsDoc {

    //      Class
    String CLASS_AUTHENTICATION = "Application Access Management";
    String CLASS_APP = "App Management";
    String CLASS_SYNC = "Sync Management";
    String CLASS_USER = "User Management";
    String CLASS_PROFILE = "Profile Management";
    String CLASS_ROLE = "Role Management";
    String CLASS_ROLE_DEFINITION = "Role Definition Management";
    String CLASS_ROLE_DEFINITION_ADMIN = "Role Definition Admin Management";
    String CLASS_GROUP = "Group Management";

    //      Field
    String FIELD_USER_JCR_UUID = "Attribute indicating the jcrUUID of the User";
    String FIELD_ROLE_JCR_UUID = "Attribute indicating the jcrUUID of the Role";
    //      Method
    String METHOD_LOGIN_BY_CREDENTIALS = "Login a user through their credentials";
    String METHOD_LOGIN_BY_TOKEN = "Login a user through their token";
    String METHOD_LOGOUT_BY_CREDENTIALS = "Logout a user through their credentials";
    String METHOD_LOGOUT_BY_TOKEN = "Logout a user through their token";
    String METHOD_REQUEST_RECOVERY_PASSWORD = "Submit a password recovery request";
    String METHOD_RECOVERY_PASSWORD = "Retrieve your password by sending an email containing a new temporary password";
    String METHOD_CHANGE_PASSWORD = "Change your password";
    String METHOD_CHANGE_EXPIRED_PASSWORD = "Change the expired password";
    String METHOD_VERIFY_TOKEN = "Check the validity of the token";
    String METHOD_PUT_USER_PROFILE_USED = "Set the Profile Currently in Use by the Authenticated User";
    String METHOD_GET_REGEX_PASSWORD_INFO = "Retrieve the necessary regex information for correct password population";
    String METHOD_GET_ORGANIZATION_ROLE_DEFINITION = "Retrieves the identified Role Definition";
    String METHOD_POST_ORGANIZATION_ROLE_DEFINITION = "Create a Role Definition";
    String METHOD_PUT_ORGANIZATION_ROLE_DEFINITION = "Updates the identified Role Definition";
    String METHOD_SYNC_ORGANIZATION_ROLE_DEFINITION = "Synchronization of Role Definition between the Framework and the microservices";
    String METHOD_GET_ORGANIZATION_ROLE_DEFINITION_ADMIN = "Retrieves the identified Role Definition Admin";
    String METHOD_POST_ORGANIZATION_ROLE_DEFINITION_ADMIN = "Create a Role Definition Admin";
    String METHOD_PUT_ORGANIZATION_ROLE_DEFINITION_ADMIN = "Updates the identified Role Definition Admin";
    String METHOD_SYNC_ORGANIZATION_ROLE_DEFINITION_ADMIN = "Synchronization of Role Definition Admin between the Framework and the microservices";
    String METHOD_GET_ORGANIZATION_USER = "Retrieves the identified User";
    String METHOD_POST_ORGANIZATION_USER = "Create a User";
    String METHOD_PUT_ORGANIZATION_USER = "Updates the identified User";
    String METHOD_SYNC_ORGANIZATION_USER = "Synchronization of User between the Framework and the microservices";
    String METHOD_GET_ORGANIZATION_PROFILE = "Retrieves the identified Profile";
    String METHOD_POST_ORGANIZATION_PROFILE = "Create a Profile";
    String METHOD_PUT_ORGANIZATION_PROFILE = "Updates the identified Profile";
    String METHOD_SYNC_ORGANIZATION_PROFILE = "Synchronization of Profile between the Framework and the microservices";
    String METHOD_GET_ORGANIZATION_ROLE = "Retrieves the identified Role";
    String METHOD_POST_ORGANIZATION_ROLE = "Create a Role";
    String METHOD_PUT_ORGANIZATION_ROLE = "Updates the identified Role";
    String METHOD_SYNC_ORGANIZATION_ROLE = "Synchronization of Role between the Framework and the microservices";
    String METHOD_GET_ORGANIZATION_GROUP = "Retrieves the identified Group";
    String METHOD_POST_ORGANIZATION_GROUP = "Create a Group";
    String METHOD_PUT_ORGANIZATION_GROUP = "Updates the identified Group";
    String METHOD_SYNC_ORGANIZATION_GROUP = "Synchronization of Group between the Framework and the microservices";
    String METHOD_GET_ORGANIZATION_GROUP_CONTAINERS = "Retrieve possible containers of a group";
    String METHOD_GET_USER_PASSWORD_EXPIRATION_DATE = "Retrieves the password expiration date for the identified user";
    String METHOD_ADMIN_CHANGE_USER_PASSWORD = "Change the password of the identified user";
    String METHOD_GET_ORGANIGRAMMA = "Retrieve the organization chart";
    String METHOD_GET_ORGANIZATION_LOGO = "Retrieve the Organization logo";
    String METHOD_ADMIN_COUNT_QUERY = "Retrieve the number of total items of the search on the organization items previously performed through its identifying attribute";
    String METHOD_ORGANIZATION_GET_USER_ROLE_INFO = "Retrieves the information of a Role for the insertion of the profile in a User";
    String METHOD_GET_USER_ROLES_SEARCH = "Searches for roles for user insertion";
    String METHOD_SYNC = "Synchronization of organization items (User, Profile, Role...) between the Framework and the microservices";
    String METHOD_PUT_NOTIFICATION_READ = "Mark the identified notification as read";
    String METHOD_DELETE_NOTIFICATION = "Delete the identified notification";
    String METHOD_PUT_NOTIFICATION_UNREAD = "Mark the identified notification as unread";
    String METHOD_PUT_NOTIFICATION_READ_ALL = "Mark all notifications of the authenticated user profile as read";
    String METHOD_COUNT_ALL_UNREAD_NOTIFICATION = "Counts all unread notifications of the authenticated user profile";
    String METHOD_PIN_MENU = "Pin menu item for a User";
    String METHOD_UNPIN_MENU = "Unpin menu item for a User";
    String METHOD_SET_USER_AVATAR = "Set up the Authenticated User Avatar";
    String METHOD_GET_WEAKREFERENCE_ENTITY_TYPE = "Search for available values for weakreference entities";
    String METHOD_GET_COUNT_ORGANIZATION = "Return total count of Organization";
    String METHOD_GET_COUNT_APP = "Return total count of App";
    String METHOD_GROUP_PREVIEW = "Retrieve the preview of the identified Group or Organization";
    String METHOD_PROFILE_PREVIEW = "Retrieve the preview of the identified Profile";
    String METHOD_ROLE_PREVIEW = "Retrieve the preview of the identified Role";
    String METHOD_ADMIN_CHANGE_DEVELOPER_PASSWORD = "Change the password of the identified developer";
    String METHOD_GET_LAST_CREATED = "Retrieve the last n created Entities";
    String METHOD_GET_LAST_MODIFIED = "Retrieve the last n modified Entities";

    //      Other

    /* COMMENTI JAVADOC UTILIZZATI NELLE CLASSI */
    String DOC_CLASS_CONST = "Classe di Utilita contenente le variabili costanti del sistema";
    String DOC_CLASS_CONFIG = "Classe di Utilita contenente le variabili delel proprieta utilizzate nel sistema";
    String DOC_CLASS_CONFIG_CORS = "Classe di Utilita che contiene la configurazione delle Autorizzazioni CORS utilizzate nel sistema";
    String DOC_CLASS_CONFIG_SWAGGER = "Classe di Utilita che contiene la configurazione dello Swagger";
    String DOC_CLASS_PROTECTION = "Classe di Utilita che contiene i servizi relativi alla protezione dei dati con l utilizzo degli algoritmi EAS";
    String DOC_ENUM_RSQL_SEARCH_OP = "Enumerazione di Utilita per la gestione dei criteri di ricerca";
    String DOC_CLASS_RSQL_SEARCH = "Classe di gestione della ricerca generica";
    String DOC_CLASS_RSQL_MANAGE_SPEC_SEARCH = "Classe di gestione della specifica di ricerca generica";
    String DOC_CLASS_ISERVICE_ORGANIZATION = "Interfaccia per la gestione dei dati delle Organizzazioni";
    String DOC_CLASS_SERVICE_ORGANIZATION = "Classe per la gestione dei dati delle Organizzazioni";
    String DOC_CLASS_ISERVICE_GROUP = "Interfaccia per la gestione dei dati dei Gruppi Organizzativi";
    String DOC_CLASS_SERVICE_GROUP = "Classe per la gestione dei dati dei Gruppi Organizzativi";
    String DOC_CLASS_ISERVICE_CONFIG_MENU_ADMIN = "Interfaccia per la gestione dei dati del Menù di Amministratore";
    String DOC_CLASS_SERVICE_CONFIG_MENU_ADMIN = "Classe per la gestione dei dati del Menù di Amministratore";
    String DOC_CLASS_ISERVICE_USER_ON_LINE = "Interfaccia per la gestione dei dati degli Utenti On-Line";
    String DOC_CLASS_SERVICE_USER_ON_LINE = "Classe per la gestione dei dati degli Utenti On-Line";
    String DOC_CLASS_ISERVICE_USER_PROFILE_NOTIFICATION = "Interfaccia per la gestione dei dati delle Notifiche di un Profilo Utente";
    String DOC_CLASS_SERVICE_USER_PROFILE_NOTIFICATION = "Classe per la gestione dei dati delle Notifiche di un Profilo Utente";
    String DOC_CLASS_ISERVICE_USER_PROFILE_ENTITY_PROPERTY_VISIBLE = "Interfaccia per la gestione dei dati delle Proprieta Visibili dell Entita per un Profilo Utente";
    String DOC_CLASS_SERVICE_USER_PROFILE_ENTITY_PROPERTY_VISIBLE = "Classe per la gestione dei dati delle Proprieta Visibili dell Entita per un Profilo Utente";
    String FIELD_MAX_SIZE = "Attribute indicating the n last created/modified Entities to be displayed";
    String DOC_CLASS_UTILS = "Classe di Utilita";
    String DOC_CLASS_REPO_ABSTRACT = "Classe Astratta Repository per la gestione dei dati";
    String DOC_CLASS_REPO_ORGANIZATION = "Repository per la gestione dei dati delle Organizzazioni";
    String DOC_CLASS_REPO_GROUP = "Repository per la gestione dei dati dei Gruppi Organizzativi";
    String DOC_CLASS_REPO_ROLE = "Repository per la gestione dei dati dei Ruoli Applicativi";
    String DOC_CLASS_REPO_ROLE_DEFINITION = "Repository per la gestione dei dati delle Definizioni di Ruoli Applicativi";
    String DOC_CLASS_REPO_USER = "Repository per la gestione dei dati degli Utenti Applicativi";
    String DOC_CLASS_REPO_APP = "Repository per la gestione dei dati delle Apps";
    String DOC_CLASS_REPO_APP_ROLE = "Repository per la gestione dei dati delle Apps in base a determinati Ruoli";
    String DOC_CLASS_REPO_APP_PROFILE = "Repository per la gestione dei dati delle Apps in base a determinati Profili";
    String DOC_CLASS_REPO_APP_ENTITY = "Repository per la gestione dei dati delle Entity in base a determinate Apps";
    String DOC_CLASS_REPO_CONFIG_MENU_ADMIN = "Repository per la gestione delle voci di menu degli Admin";
    String DOC_CLASS_REPO_MENU_ADMIN_USER_FAVORITE = "Repository per la gestione dei preferiti delle voci di menu degli Admin per utente";
    String DOC_CLASS_REPO_USER_PROFILE = "Repository per la gestione dei dati dei Profili Utente";
    String DOC_CLASS_REPO_USER_ON_LINE = "Repository per la gestione dei dati degli Utenti On-Line";
    String DOC_CLASS_REPO_USER_PROFILE_NOTIFICATION = "Repository per la gestione dei dati delle Notifiche di un Profilo Utente";
    String DOC_CLASS_REPO_USER_PROFILE_ENTITY_PROPERTY_VISIBLE = "Repository per la gestione dei dati delle Proprieta Visibili dell Entita per un Profilo Utente";
    String DOC_CLASS_CONTROLLER_ABSTRACT = "Classe Astratta Rest Controller per la ricerca dei dati";
    String DOC_CLASS_CONTROLLER_ORGANIZATION = "Classe Rest Controller per la gestione delle Organizzazioni";
    String DOC_CLASS_CONTROLLER_CONFIG_MENU_ADMIN = "Classe Rest Controller per la gestione delle Voci di menù dell'Amministratore";
    String DOC_CLASS_CONTROLLER_USER_PROFILE_NOTIFICATION = "Classe Rest Controller per la gestione delle Notifiche dei Profili Utente";
    String DOC_CLASS_BEAN_ORGANIZATION = "Classe Bean che mappa gli attributi dell Organizzazione";
    String DOC_CLASS_BEAN_GROUP = "Classe Bean che mappa gli attributi del Gruppo Organizzativo";
    String DOC_CLASS_BEAN_ROLE = "Classe Bean che mappa gli attributi del Ruolo Applicativo";
    String DOC_CLASS_BEAN_ROLE_DEFINITION = "Classe Bean che mappa gli attributi della Definizione di Ruolo Applicativo";
    String DOC_CLASS_BEAN_ROLE_DEFINITION_ADMIN = "Classe Bean che mappa gli attributi della Definizione di Ruolo Amministratore Applicativo";
    String DOC_CLASS_BEAN_USER = "Classe Bean che mappa gli attributi dell Utente Applicativo";
    String DOC_CLASS_BEAN_ADMIN_TYPE_CONFIG_MENU = "Classe Bean che mappa gli attributi del associazione tra Voce di Menù e Tipo di Amministratore";
    String DOC_CLASS_BEAN_CONFIG_MENU_ADMIN = "Classe Bean che mappa gli attributi della Voce di Menu dell'Amministratore";
    String DOC_CLASS_BEAN_USER_PROFILE = "Classe Bean che mappa gli attributi del Profilo Utente";
    String DOC_CLASS_BEAN_USER_PROFILE_ENTITY_PROPERTY_VISIBLE = "Classe Bean che mappa gli attributi delle Proprieta Visibili dell Entita per un Profilo Utente";
    String DOC_CLASS_BEAN_APP_ROLE = "Classe Bean che mappa gli attributi dei Role Definition per ogni Apps";
    String DOC_CLASS_BEAN_APP_PROFILE = "Classe Bean che mappa gli attributi dei Profili per ogni Apps";
    String DOC_CLASS_BEAN_MENU_ADMIN_FAVORITE = "Classe Bean che mappa gli attributi dei preferiti del menù per utente amministratore";
    String DOC_CLASS_BEAN_APP_ENTITY = "Classe Bean che mappa gli attributi delle Entities per ogni Apps";
    String DOC_CLASS_BEAN_APP = "Classe Bean che mappa gli attributi delle Apps";

    String DOC_CLASS_DTO_TOKEN = "Classe DTO che mappa gli attributi del Token";
    String DOC_CLASS_DTO_GROUP = "Classe DTO che mappa gli attributi del Gruppo Organizzativo";
    String DOC_CLASS_DTO_ROLE = "Classe DTO che mappa gli attributi del Ruolo Applicativo";
    String DOC_CLASS_DTO_USER_PROFILE = "Classe DTO che mappa gli attributi del Profilo Utente";
    String DOC_CLASS_DTO_USER_ON_LINE = "Classe DTO che mappa gli attributi dell Utente On-Line";
    String DOC_CLASS_DTO_USER_PROFILE_ENTITY_PROPERTY_VISIBLE = "Classe DTO che mappa gli attributi delle Proprieta Visibili dell Entita per un Profilo Utente";
    String DOC_CLASS_DTO_USER_PROFILE_NOTIFICATION = "Classe DTO che mappa gli attributi della Notifica del Profilo Utente";
    String DOC_CLASS_DTO_CONFIG_MENU_ADMIN = "Classe DTO che mappa gli attributi della Voce di Menù dell'Amministratore";

    /* MESSAGGI METODI */
    String DOC_FIND_BY_PK = "Metodo che restituisce i dati identificati";
    String DOC_FIND_ALL = "Metodo che restituisce l elenco di tutti i dati individuati";
    String DOC_FIND_BY_FILTERS = "Metodo che restituisce l elenco dei dati individuati filtrati dai parametri valorizzati";
    String DOC_FIND_BY_FILTERS_PAGED = "Metodo che restituisce l elenco paginato dei dati individuati filtrati dai parametri valorizzati";
    String DOC_SAVE = "Metodo che registra i dati";
    String DOC_UPDATE = "Metodo che registra i dati aggiornati";
    String DOC_GET = "Metodo che recupera i dati";
    String DOC_DELETE_BY = "Metodo che cancella i dati in base ai parametri valorizzati";
    String DOC_CONSTRUCTOR = "Costruttore di Default";
    String DOC_GET_TOKEN = "Metodo che crea e restituisce il Token Applicativo";
    String DOC_DELETE_ORGANIZATION_LOGO = "Metodo che elimina il logo dell'Organizzazione";
    String DOC_SAVE_ORGANIZATION_LOGO = "Metodo che aggiorna il logo dell'Organizzazione";
    String DOC_GET_USER_INFO = "Metodo che ritorna le informazioni dell Utente Autenticato";
    String DOC_GET_JCR_TOKEN = "Metodo che crea un nuovo Token Documentale dell Utente Autenticato";
    String DOC_LOGOUT_JCR_TOKEN = "Metodo che effettua il logout nel Documentale dell Utente Autenticato (JcrToken)";
    String DOC_GET_APP = "Metodo che ritorna l'App identificata";
    String DOC_GET_APPS_BY_PROFILE = "Metodo che ritorna la lista della Apps customizzate per profilo";

    /* MESSAGGI ATTRIBUTI */
    String DOC_FIELD_APP = "dell' App";
    String DOC_USED_RSQL_BUILDER = "Attributo builder utilizzato per la costruzione della specifica generica di ricerca";
    String DOC_USED_SEARCH_ID = "Attributo identificativo dei dati da trovare";
    String DOC_USED_UPDATE_ID = "Attributo identificativo dei dati da modificare";
    String DOC_USED_UPDATE_DATA = "Tutti i dati aggiornati da registrare";
    String DOC_USED_ORDER_BY = "Attributo da utilizzare per ordinare i dati";
    String DOC_USED_TYPE_ORDER = "Attributo che indica la tipologia d ordinamento dei dati (ASC/DESC)";
    String DOC_USED_FILTERS = "Attributo contenente i parametri da utilizzare nella ricerca dei dati";
    String DOC_USED_LIMIT = "Attributo della quantita massima di dati da individuare";
    String DOC_USED_OFFSET = "Attributo del numero della pagina dei dati da visualizzare";
    String DOC_USED_REPOSITORY = "Attributo Repository utilizzato";
    String DOC_USED_CLASS_TYPE = "Attributo della Tipologia di Oggetto da utilizzare per reperire gli attributi";
    String DOC_USED_OBJECT = "Attributo Object utilizzato per il Mapping";
    String DOC_USED_DTO = "Attributo DTO utilizzato per il Mapping";
    String DOC_USED_TOKEN = "Attributo TOKEN utilizzato per accedere ai dati";
    String DOC_USED_HTTP_HEADERS = "Attributo HttpHeaders utilizzato per le chiamate tra Microservizi";
    String DOC_FIELD_ID = "Attributo identificativo dei dati";
    String DOC_FIELD_ATTRIBUTE = "Attributo ";
    String DOC_FIELD_ORGANIZATION = "dell Organizzazione";
    String DOC_FIELD_GROUP = "del Gruppo Organizzativo";
    String DOC_FIELD_ROLE = "del Ruolo Applicativo";
    String DOC_FIELD_ROLE_DEFINITION = "della Definizione di Ruolo Applicativo";
    String DOC_FIELD_ROLE_DEFINITION_ADMIN = "della Definizione di Ruolo Amministratore Applicativo";
    String DOC_FIELD_USER = "dell Utente Applicativo";
    String DOC_FIELD_ADMIN_TYPE = "del Tipo di Admin Applicativo";
    String DOC_FIELD_CONFIG_MENU_ADMIN = "della Configurazione del Menù dell'Admin";
    String DOC_FIELD_USER_PROFILE = "del Profilo Utente";
    String DOC_FIELD_APP_ROLE = "dell' App per determinati Ruoli";
    String DOC_FIELD_APP_PROFILE = "dell' App per determinati Profili";
    String DOC_FIELD_APP_DEFAULT = "dell' App di default";
    String DOC_FIELD_MENU_ADMIN_USER_FAVORITE = "delle voci di menù preferite dell'utente";
    String DOC_FIELD_APP_OPEN = "dell' ultima App aperta";
    String DOC_FIELD_APP_ENTITY = "dellE Entity per determinate App";
    String DOC_FIELD_USER_ON_LINE = "dell Utente On-Line";
    String DOC_FIELD_USER_PROFILE_ENTITY_PROPERTY_VISIBLE = "della Proprieta Visibile dell Entita per un Profilo Utente";
    String DOC_FIELD_DOC_LOG_SYSTEM = "del Log di Sistema";
    String DOC_FIELD_TOKEN = "del Token";
    String DOC_FIELD_USER_PROFILE_NOTIFICATION = "della Notifica del Profilo Utente";
    String DOC_FIELD_TO_CONTROL_JSON = "Attributo con i dati da controllare (JSON valido)";
    String DOC_USED_POST_DATA = "Attributo con i nuovi dati da registrare";
    String DOC_USED_DELETE_ID = "Attributo identificativo dei dati da eliminare";
    String DOC_USED_DELETE_OBJECT = "Attributo dei dati da eliminare";
    String DOC_USED_JCR_TOKEN = "Attributo TOKEN della connessione al Documentale";
    String DOC_USED_KEY_SESSION = "Chiave univoca generata dal front-end che indica la sessione attualmente in uso";
    String DOC_USED_ZOON_CLIENT = "Client da cui parte la chiamata";
    String DOC_USED_SEARCH_KEY = "Attributo identificativo della ricerca";
    String DOC_USED_RSQL = "Query RSQL utilizzata all'interno del metodo";
    String DOC_USED_COUNTACCESS_TIME = "String utilizzate all'interno del metodo";

}
