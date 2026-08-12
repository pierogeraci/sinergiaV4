package it.hndigee.zoon.log.manager.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST_JDOC}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public class ConstantsDoc {

    /* COMMENTI JAVADOC UTILIZZATI NELLE CLASSI */
    public static final String DOC_COPYRIGHT = "Copyright (c) HNDIGEE S.r.l. Humanativa Group Company";
    public static final String DOC_VERSION = "1.0.0";

    public static final String DOC_CLASS_CONST_JDOC = "Classe di Utilita contenente le variabili costanti utilizzate nella documentazione";
    public static final String DOC_CLASS_CONST = "Classe di Utilita contenente le variabili costanti del sistema";
    public static final String DOC_CLASS_CONST_SWAGGER = "Classe di Utilita che contiene le variabili costanti utilizzate nella generazione dello Swagger";
    public static final String DOC_CLASS_CONFIG = "Classe di Utilita che contiene le variabili delle proprieta utilizzate nel sistema";
    public static final String DOC_CLASS_CONFIG_CORS = "Classe di Utilita che contiene la configurazione delle Autorizzazioni CORS utilizzate nel sistema";
    public static final String DOC_CLASS_CONFIG_SWAGGER = "Classe di Utilita che contiene la configurazione dello Swagger";
    public static final String DOC_CLASS_TEST_SYSTEM = "Classe per la gestione dei test unitari relativi ai Log di Sistema";
    public static final String DOC_CLASS_TEST_USER = "Classe per la gestione dei test unitari relativi ai Log dell Utente";
    public static final String DOC_CLASS_RSQL_PARSER = "Classe di Utilita per il parser dei criteri di ricerca";
    public static final String DOC_CLASS_RSQL_BEAN_CRITERIA = "Classe Bean di Utilita per la gestione dei criteri di ricerca";
    public static final String DOC_ENUM_RSQL_SEARCH_OP = "Enumerazione di Utilita per la gestione dei criteri di ricerca";
    public static final String DOC_CLASS_RSQL_SPEC_SEARCH = "Classe di Utilita per le specifiche dei criteri di ricerca";
    public static final String DOC_CLASS_RSQL_SEARCH = "Classe di gestione della ricerca generica";
    public static final String DOC_CLASS_RSQL_MANAGE_SPEC_SEARCH = "Classe di gestione della specifica di ricerca generica";
    public static final String DOC_CLASS_ISERVICE_DOC = "Interfaccia per la gestione dei dati applicativi";
    public static final String DOC_CLASS_SERVICE_DOC = "Classe per la gestione dei dati applicativi";
    public static final String DOC_CLASS_UTILS = "Classe di Utilita";
    public static final String DOC_CLASS_REPO_ABSTRACT = "Classe Astratta Repository per la gestione dei dati";
    public static final String DOC_CLASS_REPO_LOG_USER = "Repository per la gestione dei dati dei Log dell Utente";
    public static final String DOC_CLASS_REPO_LOG_SYSTEM = "Repository per la gestione dei dati dei Log di Sistema";
    public static final String DOC_CLASS_REPO_HISTORICAL_LOG_USER = "Repository per la gestione dei dati dello Storico dei Log dell Utente";
    public static final String DOC_CLASS_REPO_HISTORICAL_LOG_SYSTEM = "Repository per la gestione dei dati dello Storico dei Log di Sistema";
    public static final String DOC_CLASS_REPO_CONFIG_LOG = "Repository per la gestione dei dati della Configurazione dei Log";
    public static final String DOC_CLASS_CONTROLLER_ABSTRACT = "Classe Astratta Rest Controller per la ricerca dei dati";
    public static final String DOC_CLASS_CONTROLLER_LOG_SYSTEM = "Classe Rest Controller per la gestione dei Log di Sistema";
    public static final String DOC_CLASS_CONTROLLER_LOG_USER = "Classe Rest Controller per la gestione dei Log dell Utente";
    public static final String DOC_CLASS_CONTROLLER_CONFIG_LOG = "Classe Rest Controller per la gestione della Configurazione dei Log";
    public static final String DOC_CLASS_BEAN_LOG_USER = "Classe Bean che mappa gli attributi del Log dell Utente";
    public static final String DOC_CLASS_BEAN_HISTORICAL_LOG_USER = "Classe Bean che mappa gli attributi dello storico del Log dell Utente";
    public static final String DOC_CLASS_BEAN_LOG_SYSTEM = "Classe Bean che mappa gli attributi del Log di Sistema";
    public static final String DOC_CLASS_BEAN_HISTORICAL_LOG_SYSTEM = "Classe Bean che mappa gli attributi dello storico del Log di Sistema";
    public static final String DOC_CLASS_BEAN_CONF_LOG = "Classe Bean che mappa gli attributi della configurazione del Log";
    public static final String DOC_CLASS_DTO = "Classe DTO che mappa gli attributi dell oggetto";
    public static final String DOC_CLASS_DTO_LOG_USER = "Classe DTO che mappa gli attributi del Log dell Utente";
    public static final String DOC_CLASS_DTO_LOG_SYSTEM = "Classe DTO che mappa gli attributi del Log di Sistema";
    public static final String DOC_CLASS_JOB_USER = "Job per la Storicizzazione dei Log dell Utente";
    public static final String DOC_CLASS_JOB_SYSTEM = "Job per la Storicizzazione dei Log di Sistema";

    /* MESSAGGI DI VALIDAZIONE UTILIZZATI NEI DTO */
    public static final String DOC_EMPTY_DATA = "Dati obbligatori, non possono essere vuoti!";
    public static final String DOC_BLANK_DATA = "I dati che non possono contenere solo spazi vuoti!";
    public static final String DOC_MAX_DATA = "Valore troppo grande!";
    public static final String DOC_DATA_FORMAT = "Valore non valido!";
    public static final String DOC_NUMBER_FORMAT = "Valore intero non valido!";

    /* MESSAGGI WS REST */
    public static final String MSG_ERROR_BAD_REQUEST = "Errore nella richiesta, prego controllare!";
    public static final String MSG_ERROR_NOT_FOUND = "Dati non trovati!";
    public static final String MSG_ERROR_PRECONDITION_FAILED = "Dati non corretti, prego controllare!";
    public static final String MSG_ERROR_GENERAL = "Errore applicativo, prego contattare l amministratore del sistema!";
    public static final String MSG_ERROR_DELETE_DATA_USED = "Errore: i dati utilizzati nell applicazione non possono essere eliminati!";

    /* MESSAGGI METODI */
    public static final String DOC_FIND_BY_PK = "Metodo che restituisce i dati identificati";
    public static final String DOC_FIND_ALL = "Metodo che restituisce l elenco di tutti i dati individuati";
    public static final String DOC_FIND_BY_FILTERS = "Metodo che restituisce l elenco dei dati individuati filtrati dai parametri valorizzati";
    public static final String DOC_FIND_BY_FILTERS_PAGED = "Metodo che restituisce l elenco paginato dei dati individuati filtrati dai parametri valorizzati";
    public static final String DOC_SAVE = "Metodo che registra i dati";
    public static final String DOC_UPDATE = "Metodo che registra i dati aggiornati";
    public static final String DOC_DELETE_BY = "Metodo che cancella i dati in base ai parametri valorizzati";
    public static final String DOC_DELETE_BY_ID_DATA_ASSOCIATED = "Metodo che cancella i dati in base all identificativo dei dati associati";
    public static final String DOC_CONSTRUCTOR = "Costruttore di Default";
    public static final String DOC_CONSTRUCTOR_DATA = "Costruttore con attributi";
    public static final String DOC_SET_FROM_DTO = "Metodo che valorizza i dati dell oggetto in base al suo rispettivo DTO";
    public static final String DOC_HISTORICIZES = "Metodo per storicizzare i log";
    public static final String DOC_ACTIVE_LEVEL = "Metodo per controllare se il livello utilizzato sia abilitato da configurazione";
    public static final String DOC_CREATE_SCHEDULER = "Metodo per creare lo scheduler per una determinata configurazione";
    public static final String DOC_DELETE_SCHEDULER = "Metodo per eliminare lo scheduler per una determinata configurazione";
    public static final String DOC_FROM_LOG_TO_HISTORICAL = "Metodo che valorizza i dati  dell oggetto MyHistoricalLog in base all oggetto MyLog";

    /* MESSAGGI ATTRIBUTI */
    public static final String DOC_USED_RSQL_OP_MAP = "Attributo mappa delle operazioni";
    public static final String DOC_USED_RSQL_REGEX_CRITERIA = "Attributo regex dei criteri";
    public static final String DOC_USED_RSQL_ENUM_VALID_OP = "Attributo Enumerazione degli operatori validi";
    public static final String DOC_USED_RSQL_BUILDER = "Attributo builder utilizzato per la costruzione della specifica generica di ricerca";
    public static final String DOC_USED_SEARCH_ID = "Attributo identificativo dei dati da trovare";
    public static final String DOC_USED_UPDATE_ID = "Attributo identificativo dei dati da modificare";
    public static final String DOC_USED_UPDATE_DATA = "Tutti i dati aggiornati da registrare";
    public static final String DOC_USED_ORDER_BY = "Attributo da utilizzare per ordinare i dati";
    public static final String DOC_USED_TYPE_ORDER = "Attributo che indica la tipologia d ordinamento dei dati (ASC/DESC)";
    public static final String DOC_USED_FILTERS = "Attributo contenente i parametri da utilizzare nella ricerca dei dati";
    public static final String DOC_USED_LIMIT = "Attributo della quantita massima di dati da individuare";
    public static final String DOC_USED_OFFSET = "Attributo del numero della pagina da visualizzare i dati";
    public static final String DOC_USED_SERVICE = "Attributo Service utilizzato";
    public static final String DOC_USED_REPOSITORY = "Attributo Repository utilizzato";
    public static final String DOC_USED_CLASS_TYPE = "Attributo della Tipologia di Oggetto da utilizzare per reperire gli attributi";
    public static final String DOC_USED_OBJECT = "Attributo Object utilizzato per il Mapping";
    public static final String DOC_USED_DTO = "Attributo DTO utilizzato per il Mapping";
    public static final String DOC_FIELD_ID = "Attributo identificativo dei dati";
    public static final String DOC_FIELD_ID_DATA_ASSOCIATED = "Attributo identificativo dei dati associati";
    public static final String DOC_FIELD_ATTRIBUTE = "Attributo ";
    public static final String DOC_FIELD_DOC_LOG_USER = "del Log dell Utente";
    public static final String DOC_FIELD_DOC_LOG_SYSTEM = "del Log di Sistema";
    public static final String DOC_FIELD_HISTORICAL_LOG = "dello storico del Log";
    public static final String DOC_FIELD_DOC_CONFIG_LOG = "della configurazione del LogManager";
    public static final String DOC_USED_POST_DATA = "Attributo con i nuovi dati da registrare";
    public static final String DOC_USED_DELETE_ID = "Attributo identificativo dei dati da eliminare";
    public static final String DOC_USED_LOG_TYPE = "Tipologia (SYSTEM, USER) del Log";
    public static final String DOC_USED_LOG_LEVEL = "Livello (INFO, WARNING, ERROR, CRITICAL) del Log";
    public static final String DOC_USED_CONFIG_LOG = "Attributo utilizzato per l oggetto di Configurazione dei Log";
    public static final String DOC_USED_SCHEDULER = "Attributo Scheduler";
    public static final String DOC_USED_CONTROLLER = "Attributo Controller utilizzato";
    public static final String DOC_USED_CREATION_DATE = "Attributo Data di Creazione utilizzato";
    public static final String DOC_USED_SYSTEM = "Sistema dal quale viene registrato il Log";
    public static final String DOC_USED_ID_OWNER = "Attributo identificativo del proprietario del Log";
    public static final String DOC_FIELD_TO_CONTROL_JSON = "Attributo con i dati da controllare (JSON valido)";

}