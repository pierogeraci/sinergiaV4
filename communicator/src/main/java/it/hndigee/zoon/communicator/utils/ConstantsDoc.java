package it.hndigee.zoon.communicator.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST_JDOC}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public class ConstantsDoc {


    private final String value;

    ConstantsDoc(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }



    /* COMMENTI JAVADOC UTILIZZATI NELLE CLASSI */
    public static final String DOC_COPYRIGHT = "Copyright (c) HNDIGEE S.r.l. Humanativa Group Company";
    public static final String DOC_VERSION = "1.0.0";

    public static final String DOC_CLASS_CONST = "Classe di Utilita contenente le variabili costanti del sistema";
    public static final String DOC_CLASS_CONST_SWAGGER = "Classe di Utilita che contiene le variabili costanti utilizzate nella generazione dello Swagger";
    public static final String DOC_CLASS_CONFIG = "Classe di Utilita che contiene le variabili delle properties utilizzate nel sistema";
    public static final String DOC_CLASS_CONFIG_CORS = "Classe di Utilita che contiene la configurazione delle Autorizzazioni CORS utilizzate nel sistema";
    public static final String DOC_CLASS_CONFIG_SWAGGER = "Classe di Utilita che contiene la configurazione dello Swagger";
    public static final String DOC_CLASS_RSQL_PARSER = "Classe di Utilita per il parser dei criteri di ricerca";
    public static final String DOC_CLASS_RSQL_BEAN_CRITERIA = "Classe Bean di Utilita per la gestione dei criteri di ricerca";
    public static final String DOC_ENUM_RSQL_SEARCH_OP = "Enumerazione di Utilita per la gestione dei criteri di ricerca";
    public static final String DOC_CLASS_RSQL_SPEC_SEARCH = "Classe di Utilita per le specifiche dei criteri di ricerca";
    public static final String DOC_CLASS_RSQL_SEARCH = "Classe di gestione della ricerca generica";
    public static final String DOC_CLASS_RSQL_MANAGE_SPEC_SEARCH = "Classe di gestione della specifica di ricerca generica";
    public static final String DOC_CLASS_ISERVICE_LOG = "Interfaccia per la gestione dei dati del Log";
    public static final String DOC_CLASS_SERVICE_LOG = "Classe per la gestione dei dati del Log";
    public static final String DOC_CLASS_ISERVICE_SEND_MAIL = "Interfaccia per lo Invio delle Mail";
    public static final String DOC_CLASS_SERVICE_SEND_MAIL = "Classe per lo Invio delle Mail";
    public static final String DOC_CLASS_ISERVICE_MAIL_CATALOG = "Interfaccia per la gestione dei dati della Mail";
    public static final String DOC_CLASS_SERVICE_MAIL_CATALOG = "Classe per la gestione dei dati della Mail";
    public static final String DOC_CLASS_ISERVICE_MAIL_ATTACHMENT = "Interfaccia per la gestione dei dati dell Allegato della Mail";
    public static final String DOC_CLASS_SERVICE_MAIL_ATTACHMENT = "Classe per la gestione dei dati dell Allegato della Mail";
    public static final String DOC_CLASS_ISERVICE_MAIL_SENDING_QUEUE = "Interfaccia per la gestione dei dati della Coda di Invio della Mail";
    public static final String DOC_CLASS_SERVICE_MAIL_SENDING_QUEUE = "Classe per la gestione dei dati della Coda di Invio della Mail";
    public static final String DOC_CLASS_UTILS = "Classe di Utilita";
    public static final String DOC_CLASS_REPO_ABSTRACT = "Classe Astratta Repository per la gestione dei dati";
    public static final String DOC_CLASS_REPO_MAIL_CATALOG = "Repository per la gestione dei dati della Mail";
    public static final String DOC_CLASS_REPO_MAIL_ATTACHMENT = "Repository per la gestione dei dati dell Allegato della Mail";
    public static final String DOC_CLASS_REPO_MAIL_SENDING_QUEUE = "Repository per la gestione della coda di Invio della Mail";
    public static final String DOC_CLASS_CONTROLLER_ABSTRACT = "Classe Astratta Rest Controller per la ricerca dei dati";
    public static final String DOC_CLASS_CONTROLLER_MAIL_CATALOG = "Classe Rest Controller per la gestione della Mail";
    public static final String DOC_CLASS_CONTROLLER_MAIL_REGISTRATION = "Classe Rest Controller per la registrazione delle Mail da Inviare";
    public static final String DOC_CLASS_CONTROLLER_MAIL_SEND = "Classe Rest Controller per Invio Email";

    public static final String DOC_CLASS_BEAN_EMAIL = "Classe Bean che mappa gli attributi della Mail";
    public static final String DOC_CLASS_BEAN_ATTACHMENT = "Classe Bean che mappa gli attributi dello Allegato della Mail";
    public static final String DOC_CLASS_BEAN_QUEUE = "Classe Bean che mappa gli attributi della coda d invio della Mail";
    public static final String DOC_CLASS_DTO_LOG_SYSTEM = "Classe DTO che mappa gli attributi del Log di Sistema";
    public static final String DOC_CLASS_DTO_EMAIL = "Classe DTO che mappa gli attributi della Mail";
    public static final String DOC_CLASS_DTO_ATTACHMENT = "Classe DTO che mappa gli attributi della Mail";
    public static final String DOC_CLASS_DTO_QUEUE = "Classe DTO che mappa gli attributi della Coda di Invio della Mail";
    public static final String DOC_CLASS_DTO_REGISTRATION = "Classe DTO che mappa tutti gli attributi per registrare una Mail da Inviare";
    public static final String DOC_CLASS_JOB = "Job che esegue l invio della Mail schedulata";

    /* MESSAGGI WS REST */
    public static final String MSG_ERROR_PRECONDITION_FAILED = "Dati non corretti, prego controllare!";
    public static final String MSG_ERROR_SAVING_DATA_DB = "Problema nella registrazione dei dati, prego controllare!";
    public static final String MSG_ERROR_GENERAL = "Errore applicativo, prego contattare l amministratore del sistema!";
    public static final String MSG_ERROR_DELETE_DATA_USED = "Errore: i dati utilizzati nell applicazione non possono essere eliminati!";

    /* MESSAGGI METODI */
    public static final String DOC_CREATE_SYS_LOG = "Metodo che restituisce l oggetto MySystemLogDTO impostato";
    public static final String DOC_FIND_BY_PK = "Metodo che restituisce i dati identificati";
    public static final String DOC_FIND_ALL = "Metodo che restituisce l elenco di tutti i dati individuati";
    public static final String DOC_FIND_BY_FILTERS = "Metodo che restituisce l elenco dei dati individuati filtrati dai parametri valorizzati";
    public static final String DOC_FIND_BY_FILTERS_PAGED = "Metodo che restituisce l elenco paginato dei dati individuati filtrati dai parametri valorizzati";
    public static final String DOC_SAVE = "Metodo che registra i dati";
    public static final String DOC_DELETE_BY = "Metodo che cancella i dati in base ai parametri valorizzati";
    public static final String DOC_CONSTRUCTOR = "Costruttore di Default";
    public static final String DOC_CONSTRUCTOR_DATA = "Costruttore con attributi";
    public static final String DOC_SEND_EMAIL = "Metodo che invia la Mail";
    public static final String DOC_SEND_MAIL_FROM_QUEUE = "Metodo che invia la Mail registrata nella Coda d Invio";
    public static final String DOC_FIND_ALL_MAIL_TO_BE_SENT = "Metodo che restituisce l elenco con tutte la Mail nella Coda ancora da Inviare";

    /* MESSAGGI ATTRIBUTI */
    public static final String DOC_USED_RSQL_OP_MAP = "Attributo mappa delle operazioni";
    public static final String DOC_USED_RSQL_REGEX_CRITERIA = "Attributo regex dei criteri";
    public static final String DOC_USED_RSQL_ENUM_VALID_OP = "Attributo Enumerazione dei operatori validi";
    public static final String DOC_USED_RSQL_BUILDER = "Attributo builder utilizzato per la costruzione della specifica generica di ricerca";
    public static final String DOC_USED_SEARCH_ID = "Attributo identificativo dei dati da trovare";
    public static final String DOC_USED_UPDATE_DATA = "Tutti i dati aggiornati da registrare";
    public static final String DOC_USED_ORDER_BY = "Attributo da utilizzare per ordinare i dati";
    public static final String DOC_USED_TYPE_ORDER = "Attributo che indica la tipologia d ordinamento dei dati (ASC/DESC)";
    public static final String DOC_USED_FILTERS = "Attributo contenente i parametri da utilizzare nella ricerca dei dati";
    public static final String DOC_USED_LIMIT = "Attributo della quantita massima di dati da individuare";
    public static final String DOC_USED_OFFSET = "Attributo del numero della pagina da visualizzare i dati";
    public static final String DOC_USED_SERVICE = "Attributo Service utilizzato";
    public static final String DOC_USED_REPOSITORY = "Attributo Repository utilizzato";
    public static final String DOC_USED_CONFIG_PROPERTIES = "Attributo Properties di Configurazione utilizzato";
    public static final String DOC_USED_REST_TEMPLATE = "Attributo RestTemplate utilizzato";
    public static final String DOC_USED_CLASS_TYPE = "Attributo della Tipologia di Oggetto da utilizzare per reperire gli attributi";
    public static final String DOC_FIELD_DOC_LOG_SYSTEM = "del Log di Sistema";
    public static final String DOC_USED_OBJECT = "Attributo object utilizzato per il Mapping";
    public static final String DOC_FIELD_ID = "Attributo identificativo dei dati";
    public static final String DOC_FIELD_ATTRIBUTE = "Attributo ";
    public static final String DOC_FIELD_EMAIL = "della Mail";
    public static final String DOC_FIELD_ATTACHMENT = "dell Allegato";
    public static final String DOC_FIELD_QUEUE = "della Coda d Invio Mail";
    public static final String DOC_FIELD_REGISTRATION = "della Registrazione della Mail (Allegati) nella Coda d Invio Mail";
    public static final String DOC_USED_ID_MAIL_ASSOCIATED = "Attributo identificativo della Mail dell Allegato";
    public static final String DOC_USED_FILE = "Allegato da registrare";
    public static final String DOC_SCHEDULER_INTERVAL = "Attributo che indica l intervallo di schedulazione d invio Mail";
    public static final String DOC_USED_POST_DATA = "Attributo con i nuovi dati da registrare";
    public static final String DOC_USED_DELETE_ID = "Attributo identificativo dei dati da eliminare";
    public static final String DOC_USED_DELETE_OBJECT = "Attributo contenente i dati da eliminare";
    public static final String MAIL_DTO = "mail-DTO";

}
