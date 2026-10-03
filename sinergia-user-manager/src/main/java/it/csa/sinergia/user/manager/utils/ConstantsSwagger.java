package it.csa.sinergia.user.manager.utils;


public interface ConstantsSwagger {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    String SWAGGER_TITLE = "Zoon User Manager API Reference - versione ";
    String SWAGGER_DES = "<p>Questi sono i servizi disponibili dal MicroServizio User Manager appartenente alla Piattaforma zoon.</p>"
            + "<p>I servizi di ricerca sono implementati utilizzando RSQL, un linguaggio di query per il filtraggio parametrizzato di voci in API RESTful, basato su FIQL (Feed Item Query Language).<br>\r\n"
            + "RSQL usa operatori semplici e compositi che possono essere utilizzati per creare query di base e complesse, questi sono elencati nella tabella: </p>\r\n"
            + "<table style=\"width: 20%;\" border=\"1\" cellpadding=\"10\">\r\n" + "	<tbody>\r\n"
            + "		<tr><td align=\"center\">Operatore</td><td align=\"center\">Descrizione</td></tr>\r\n"
            + "		<tr><td align=\"center\"> == </td><td align=\"center\">Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> != </td><td align=\"center\">Not Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =gt= </td><td align=\"center\">Greater Than</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =ge= </td><td align=\"center\">Greater Or Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =lt= </td><td align=\"center\">Less Than</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =le= </td><td align=\"center\">Less Or Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =in= </td><td align=\"center\">In</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =out= </td><td align=\"center\">Not in</td></tr>\r\n"
            + "		<tr><td align=\"center\"> ==* </td><td align=\"center\">start with</td></tr>\r\n"
            + "	</tbody>\r\n" + "</table>\r\n"
            + "<p>Questi operatori possono essere utilizzati per eseguire qualsiasi tipo di query semplici, ad esempio:</p>\r\n"
            + "<p>nome==Pippo: trova tutte le persone con nome uguale a Pippo<br>\r\n"
            + "via!=Roma: trova tutte le persone che non vivono nella via Roma<br>\r\n"
            + "age=gt=10: trova tutte le persone con età superiore a 10 anni (esclusive)<br>\r\n"
            + "age=ge=10: trova tutte le persone con età superiore a 10 anni (inclusive)<br>\r\n"
            + "house=lt=3: trova tutte le persone che hanno almeno 3 case<br>\r\n"
            + "house=le=3: trova tutte le persone che hanno almeno 3 o solo 3 case</p>\r\n"
            + "<p>Nella tabella seguente sono elencati due operatori di join:</p>\r\n"
            + "<table style=\"width: 20%;\" border=\"1\" cellpadding=\"10\">\r\n" + "	<tbody>\r\n"
            + "		<tr><td align=\"center\">Operatore</td><td align=\"center\">Descrizione</td></tr>\r\n"
            + "		<tr><td align=\"center\"> ; </td><td align=\"center\"> AND </td></tr>\r\n"
            + "		<tr><td align=\"center\"> , </td><td align=\"center\"> OR </td></tr>\r\n"
            + "	</tbody>\r\n" + "</table>\r\n"
            + "<p>Questi due operatori possono essere utilizzati per unire le query semplici e creare query più coinvolte che possono essere complesse come richiesto. Ecco alcuni esempi:</p>\r\n"
            + "<p>age=gt=10; age=lt=20: trova tutte le persone con più di 10 anni e meno di 20 anni<br>\r\n"
            + "age=lt=5, age=gt=30: trova tutte le persone con meno di 5 anni o più di 30 anni<br>\r\n"
            + "age=gt=10; age=lt=20; (via==Roma, via==Hero): trova tutte le persone con più di 10 anni e meno di 20 anni e che vivono a via Roma o a via Hero.</p>";
    String SWAGGER_CONTROLLER_ORGANIZATION = "Gestione delle Organizzazioni";
    String SWAGGER_CONTROLLER_USER_PROFILE_NOTIFICATION = "Gestione delle Notifiche dei Profili Utente";
    String SWAGGER_CONTROLLER_CONFIG_MENU_ADMIN = "Gestione delle Voci di Menù dell'amministratore";

    /* COMMENTI SWAGGER DEI ATTRIBUTI UTILIZZATI NEL MICROSERVIZIO */
    String SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL = "Descrizione Multilingua ({'it':'XXX','en':'YYY'}) da registrare nel Log";
    String SWAGGER_FIELD_APP_LIST_ENTITY = "Lista Nomi Entity per l'App";
    String SWAGGER_FIELD_APP_LIST_ID_ROLE = "Lista Id Role per l'App";
    String SWAGGER_FIELD_ID = "Attributo identificativo dei dati";
    String SWAGGER_FIELD_ID_ORGANIZATION = "Attributo identificativo dell'Organizzazione";
    String SWAGGER_FIELD_ID_ADMIN_TYPE = "Attributo identificativo del Tipo di Amministratore";
    String SWAGGER_FIELD_ID_USER = "Attributo identificativo dell'Utente Applicativo";
    String SWAGGER_FIELD_ID_USER_CREATOR = "Attributo identificativo dell'Utente Applicativo creatore dell'App";
    String SWAGGER_FIELD_ID_USER_MODIFICATOR = "Attributo identificativo dell'Utente Applicativo modificatore dell'App";
    String SWAGGER_FIELD_ID_APP = "Attributo identificativo dell'App";
    String SWAGGER_FIELD_ID_ROLE = "Attributo identificativo del Ruolo Applicativo";
    String SWAGGER_FIELD_ID_USER_PROFILE = "Attributo identificativo del Profilo Utente";
    String SWAGGER_FIELD_ENTITY_ACTION_JCR_PROPERTY_NAME = "Nome nel Documentale della Proprietà Visibile dell' 'Entità disponibile nel Profilo Utente";
    String SWAGGER_FIELD_APP_TOKEN = "Token d'accesso Applicativo dell'Utente Autenticato";
    String SWAGGER_FIELD_JCR_URL = "Attributo URL utilizzato per la connessione al Documentale";
    String SWAGGER_FIELD_JCR_TOKEN = "Token Documentale d'accesso della Sessione Documentale per l'Utente Autenticato";
    String SWAGGER_FIELD_ORGANIZATION_CUSTOMER_NAME = "Nome dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_ADDRESS = "Indirizzo dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_PHONE_NUMBER = "Numero di Telefono dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_EMAIL_ADDRESS = "Indirizzo E-mail dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_PEC_ADDRESS = "Indirizzo PEC dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_WEBSITE = "Sito Web dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_CONTACT_PERSON = "Nominativo del Contatto di Riferimento dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_CONTACT_PHONE_NUMBER = "Numero di Telefono del Contatto di Riferimento dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_CONTACT_CELLULAR_NUMBER = "Numero di Cellulare del Contatto di Riferimento dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_CONTACT_EMAIL_ADDRESS = "Indirizzo E-mail del Contatto di Riferimento dell'Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_ACTIVE = "Identifica se l'Organizzazione è Attiva";
    String SWAGGER_FIELD_ORGANIZATION_INTERNAL_CONTACT_PERSON = "Nominativo del Referente Aziendale (HN) di Riferimento per questa Organizzazione";
    String SWAGGER_FIELD_ORGANIZATION_LOGO = "Logo personalizzato dell'Organizzazione";
    String SWAGGER_FIELD_APP_IMAGE = "Immagine personalizzata dell'App";
    String SWAGGER_FIELD_APP_COLOR = "Colore personalizzato dell'App";
    String SWAGGER_FIELD_APP_FLAG_DEFAULT = "Flag che indica l'app di default";
    String SWAGGER_FIELD_APP_CODE = "Codice identificativo univoco dell'App";
    String SWAGGER_FIELD_APP_DEFAULT = "Flag che indica se l'app è stata impostata come quella di default";
    String SWAGGER_FIELD_GROUP_JCR_UUID = "Identificativo Documentale del Gruppo Organizzativo";
    String SWAGGER_FIELD_ROLE_JCR_UUID = "Identificativo Documentale del Ruolo Applicativo";
    String SWAGGER_FIELD_ROLE_DEFINITION_JCR_UUID = "Identificativo Documentale della Definizione del Ruolo";
    String SWAGGER_FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID = "Identificativo Documentale della Definizione del Ruolo Amministratore";
    String SWAGGER_FIELD_USER_JCR_UUID = "Identificativo Documentale dell'Utente Applicativo";
    String SWAGGER_FIELD_USER_CREATION_DATE = "Data di Registrazione dell'Utente Applicativo";
    String SWAGGER_FIELD_APP_CREATION_DATE = "Data di Registrazione dell'App";
    String SWAGGER_FIELD_APP_LAST_MODIFICATION_DATE = "Data dell'Ultima Modifica dell'App";
    String SWAGGER_FIELD_USER_USERNAME = "Utenza dell'Utente Applicativo";
    String SWAGGER_FIELD_NAME_ENTITY = "Nome della Entity";
    String SWAGGER_FIELD_ORDER = "Attributo indicante l'ordine";
    String SWAGGER_FIELD_USER_EMAIL_ADDRESS = "Indirizzo E-mail dell'Utente Applicativo";
    String SWAGGER_FIELD_USER_FILE_AVATAR = "Contenuto del File Avatar dell'Utente Applicativo";
    String SWAGGER_FIELD_USER_NAME_FILE_AVATAR = "Nome del File Avatar dell'Utente Applicativo";
    String SWAGGER_FIELD_USER_EXTENSION_FILE_AVATAR = "Estensione del File Avatar dell'Utente Applicativo";
    String SWAGGER_FIELD_USER_PROFILE_JCR_UUID = "Identificativo Documentale del Profilo Utente";
    String SWAGGER_FIELD_USER_PROFILE_JCR_NAME = "Nome nel Documentale del Profilo Utente";
    String SWAGGER_FIELD_ITEM_JCR_UUID = "Identificativo Documentale dell'Item";
    String SWAGGER_FIELD_ITEM_JCR_NAME = "Identificativo (Nome) Documentale dell'Item";
    String SWAGGER_FIELD_ITEM_TITLE = "Titolo dell'Item";
    String SWAGGER_FIELD_AUTH_LANGUAGE = "Lingua da impostare";
    String SWAGGER_FIELD_CLIENT_DATA_CREATION = "Creazione della Sessione Client dell'Utente";
    String SWAGGER_FIELD_NOTIFICATION_MESSAGE = "Messaggio della Notifica del Profilo Utente";
    String SWAGGER_FIELD_NOTIFICATION_DATE = "Data della Notifica del Profilo Utente";
    String SWAGGER_FIELD_NOTIFICATION_READ = "Indica se la Notifica del Profilo Utente è stata letta";
    String SWAGGER_FIELD_SYNC_SESSION = "Identificativo della Sessione di Caricamento dei dati del Documentale";
    String SWAGGER_FIELD_ADMIN_NAME_MULTILINGUAL = "Nome Multilingua dell' Applicazione";
    String SWAGGER_FIELD_ADMIN_DESCRIPTION_MULTILINGUAL = "Descrizione Multilingua dell' Applicazione";
    String SWAGGER_FIELD_ID_MENU_RELATED = "Identificativo del menu padre";
    String SWAGGER_FIELD_MENU_EXTERNAL_PATH = "Attributo che indica se il Path della voce di menù è riferito a un link esterno";
    String SWAGGER_FIELD_MENU_PERSISTENT = "Attributo che indica se la voce di menù è fissa";
    String SWAGGER_FIELD_MENU_PATH = "Path della voce di menù";
    String SWAGGER_FIELD_MENU_ICON = "Icona della voce di menù";
    String SWAGGER_FIELD_MENU_ORDER = "Ordine della voce di menù";
    String SWAGGER_FIELD_MENU_KEY = "Chiave della voce di menù";
    String SWAGGER_FIELD_MENU_STYLE = "Stile della voce di menù";
    String SWAGGER_FIELD_MENU_LABEL_MULTILINGUAL = "Label Multilingua della voce di menù";
    String SWAGGER_FIELD_CHILDREN_MENU = "Voci di menù figlie";
    String SWAGGER_FIELD_CONFIG_ADMIN_MENU = "Configurazione delle voci di menù";
    String SWAGGER_FIELD_APP_NAME = "Nome dell'App";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    String SWAGGER_GET_ORGANIZATION = "Organizzazione identificata";
    String SWAGGER_UPDATE_ORGANIZATION_LOGO = "Aggiorna il logo dell'Organizzazione identificata. È consigliata una risoluzione di 994×309";
    String SWAGGER_DELETE_ORGANIZATION_LOGO = "Metodo che elimina il logo dell'Organizzazione";
    String SWAGGER_GET_ROLE = "Ruolo Applicativo identificato";
    String SWAGGER_DELETE_ROLE = "Elimina fisicamente il Ruolo Applicativo identificato";
    String SWAGGER_SAVE_ROLE = "Registra un nuovo Ruolo Applicativo";
    String SWAGGER_DELETE_ROLE_DEFINITION = "Elimina fisicamente la Definizione di Ruolo Applicativo identificata";
    String SWAGGER_DELETE_ROLE_DEFINITION_ADMIN = "Elimina fisicamente la Definizione di Ruolo Amministratore Applicativo identificata";
    String SWAGGER_SAVE_ROLE_DEFINITION = "Registra una nuova Definizione di Ruolo Applicativo";
    String SWAGGER_SAVE_ROLE_DEFINITION_ADMIN = "Registra una nuova Definizione di Ruolo Amministratore Applicativo";
    String SWAGGER_DELETE_GROUP = "Elimina fisicamente il Gruppo Organizzativo identificato";
    String SWAGGER_SAVE_GROUP = "Registra un nuovo Gruppo Organizzativo";
    String SWAGGER_GET_APP = "App identificata";
    String SWAGGER_DELETE_USER = "Elimina fisicamente l'Utente Applicativo identificato";
    String SWAGGER_SAVE_USER = "Registra un nuovo Utente Applicativo";
    String SWAGGER_SAVE_APP = "Registra una nuova App";
    String SWAGGER_UPDATE_APP = "Aggiorna l' App identificata";
    String SWAGGER_DELETE_APP = "Elimina l' App identificata";
    String SWAGGER_UPDATE_LAST_OPENED_APP = "Aggiorna l'ultima App aperta per il profilo";
    String SWAGGER_GET_APPS = "Visualizza tutte le App";
    String SWAGGER_GET_APPS_BY_PROFILES = "Visualizza tutte le Apps customizzate per profilo";
    String SWAGGER_UPDATE_USER_AVATAR = "Aggiorna l'avatar dell'Utente Applicativo identificato";
    String SWAGGER_GET_USER_PROFILE = "Profilo Utente identificato";
    String SWAGGER_DELETE_USER_PROFILE = "Elimina fisicamente il Profilo Utente identificato";
    String SWAGGER_SAVE_USER_PROFILE = "Registra un nuovo Profilo Utente";
    String SWAGGER_GET_CONFIG_MENU_ADMIN = "Voce di menù dell'amministratore identificata";
    String SWAGGER_SAVE_CONFIG_MENU_ADMIN = "Registra una voce di menù dell'amministratore";
    String SWAGGER_UPDATE_CONFIG_MENU_ADMIN = "Aggiorna una voce di menù dell'amministratore identificata";
    String SWAGGER_DELETE_CONFIG_MENU_ADMIN = "Elimina una voce di menù dell'amministratore identificata";
    String SWAGGER_SEARCH_CONFIG_MENU_ADMIN = "Ricerca le voci di menù dell'amministratore in base ai parametri valorizzati";
    String SWAGGER_GET_ALL_USER_PROFILE_NOTIFICATION = "Elenco delle Notifiche del Profilo Utente identificato";
    String SWAGGER_SAVE_USER_PROFILE_NOTIFICATION = "Registra una nuova Notifica del Profilo Utente";
    String SWAGGER_UPDATE_USER_PROFILE_NOTIFICATION = "Aggiorna i dati dell'Item nelle Notifiche registrate";
    String SWAGGER_GET_USER_PROFILE_NOTIFICATION = "Notifica nel Profilo Utente";
    String SWAGGER_SEARCH_USER_PROFILE_NOTIFICATION = "Elenco delle Notifiche del Profilo Utente individuate in base ai parametri valorizzati";
    String SWAGGER_SEARCH_PAGED_USER_PROFILE_NOTIFICATION = "Elenco paginato delle Notifiche del Profilo Utente individuate in base ai parametri valorizzati";
    String SWAGGER_SAVE_USER_PROFILE_ENTITY_PROPERTY_VISIBLE = "Registra una nuova Proprietà Visibile per l'Entità del Profilo Utente";
    String SWAGGER_DECODE_TOKEN = "Decodifica del Token Applicativo";

}
