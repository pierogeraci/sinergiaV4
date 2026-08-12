package it.hndigee.zoon.entity.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST_SWAGGER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public class ConstantsSwagger {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_TITLE = "Zoon Entity API Reference - versione ";
    public static final String SWAGGER_DES = "<p>Questi sono i servizi disponibili dal MicroServizio Entity appartenente alla Piattaforma zoon.</p>"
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
    public static final String SWAGGER_CONTROLLER_ENTITY = "Gestione delle Entità Documentali";
    public static final String SWAGGER_CONTROLLER_ITEM = "Gestione degli Items delle Entità Documentali";
    public static final String SWAGGER_CONTROLLER_SYNC = "Sincronizzazione dei dati della configurazione del Documentale";
    public static final String SWAGGER_CONTROLLER_TAG_JCR = "Gestione dei Tags dell'Utente Applicativo";
    public static final String SWAGGER_CONTROLLER_WORKFLOW_ACTION = "Gestione delle Azioni del Workflow";
    public static final String SWAGGER_CONTROLLER_CHART = "Gestione dei Grafici dell'Applicativo";
    public static final String SWAGGER_CONTROLLER_NOTES_AND_ATTACHMENTS = "Gestione delle Note e degli Allegati di un Item";
    public static final String SWAGGER_CONTROLLER_ASSETS = "Gestione dei Documenti dell'Applicativo";
    public static final String SWAGGER_CONTROLLER_NOTE = "Gestione delle Note dell'Applicativo";

    /* COMMENTI SWAGGER DEI ATTRIBUTI UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_FIELD_LOG_SYSTEM = "Nome del Sistema che registra il Log";
    public static final String SWAGGER_FIELD_LOG_LEVEL = "Livello (INFO, WARNING, ERROR, CRITICAL) del Log";
    public static final String SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL = "Attività Multilingua ({'it':'XXX','en':'YYY'}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL = "Descrizione Multilingua ({'it':'XXX','en':'YYY'}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_ADDITIONAL_DATA = "Dati Aggiuntivi ({'DATA1':'XXX','DATA2':'YYY'}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_ADDITIONAL_MULTILINGUAL_DATA = "Dati Aggiuntivi Multilingua ({'it':[{'DATA1':'XXX','DATA2':'YYY'}],'en':[{'DATA1':'KKK','DATA2':'ZZZ'}]}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_USERNAME = "Username dell'Utente del Log";
    public static final String SWAGGER_FIELD_LOG_USER_ADDITIONAL_DATA = "Dati Aggiuntivi dell'Utente ({'DATA1':'XXX','DATA2':'YYY'}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_USER_ADDITIONAL_MULTILINGUAL_DATA = "Dati Aggiuntivi dell'Utente Multilingua ({'it':[{'DATA1':'XXX','DATA2':'YYY'}],'en':[{'DATA1':'KKK','DATA2':'ZZZ'}]}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_DATA_ASSOCIATED_ID = "Identificativo del Dato Applicativo al quale è associato il Log";
    public static final String SWAGGER_FIELD_LOG_OWNER_ID = "Identificativo del Proprietario del Log";
    public static final String SWAGGER_FIELD_ID = "Attributo identificativo dei dati";
    public static final String SWAGGER_FIELD_ID_ENTITY = "Attributo identificativo dei dati dell'Entità";
    public static final String SWAGGER_FIELD_ID_COMPONENT_RELATED = "Attributo identificativo dei dati del Componente Padre";
    public static final String SWAGGER_FIELD_ID_ENTITY_FIELDSET = "Attributo identificativo dei dati del raggruppamento di un Componente di un Entità";
    public static final String SWAGGER_FIELD_ID_ENTITY_COMPONENT = "Attributo identificativo dei dati di un Componente di un Entità";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT = "Componente di un Entità";
    public static final String SWAGGER_FIELD_ID_ENTITY_COMPONENT_FORM_CONFIG = "Attributo identificativo dei dati della configurazione di un Componente di un Entità quando visualizzata in una form";
    public static final String SWAGGER_FIELD_ID_ENTITY_COMPONENT_TABLE_CONFIG = "Attributo identificativo dei dati della configurazione di un Componente di un Entità quando visualizzata in una lista";
    public static final String SWAGGER_FIELD_ID_ENTITY_COMPONENT_WIDGET = "Attributo identificativo dei dati del widget di un Componente di un Entità";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_FORM_CONFIG = "Dati della configurazione di un Componente di un Entità quando visualizzata in una form";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG = "Dati della configurazione di un Componente di un Entità quando visualizzata in una tabella";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET = "Dati del widget di un Componente di un Entità";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_RELATED = "Dati del Componente Relazionato a un Componente di un Entità";
    public static final String SWAGGER_FIELD_ENTITY_ORGANIZATION_ID = "Nome del Sistema a cui appartiene l'Entità";
    public static final String SWAGGER_FIELD_ENTITY_JCR_UUID = "Attributo identificativo dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_CONTAINER_JCR_UUID = "Jcr UUID del contenitore";
    public static final String SWAGGER_FIELD_ENTITY_VERSIONABLE = "Attributo che indica se un entità è versionabile";
    public static final String SWAGGER_FIELD_ENTITY_NAME = "Nome dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_LABEL_MULTILINGUAL = "Label dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_PATH = "Path dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_COLOR = "Colore dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_ICON = "Icona dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_TITLE_MULTILINGUAL = "Titolo multilingua dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_SUBTITLE_MULTILINGUAL = "Sottotitolo multilingua dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_PRE_LOADING_CODE = "Codice javascript da eseguire prima del caricamento della Form";
    public static final String SWAGGER_FIELD_ENTITY_TYPE_ENTITY = "Attributo che indica il tipo di Entità";
    public static final String SWAGGER_FIELD_ENTITY_USE_FILTER = "Attributo che indica l'utilizzo dei filtri per il caricamento dei dati dell'Entità";
    public static final String SWAGGER_FIELD_ENTITY_CREATABLE = "Attributo che indica l'abilitazione alla creazione di un nuovo Item per questa Entità";
    public static final String SWAGGER_FIELD_ENTITY_HIDDEN_FILTER = "Attributo che indica l'abilitazione dei filtri per l'Entità";
    public static final String SWAGGER_FIELD_ENTITY_OPEN_FILTER = "Attributo che indica l'apertura di default del popup dei filtri per l'Entità";
    public static final String SWAGGER_FIELD_ENTITY_FAVORITE = "Attributo che indica l'abilitazione della colonna dei favoriti per questa Entità";
    public static final String SWAGGER_FIELD_ENTITY_MULTIPLE_SELECTION = "Attributo che indica l'abilitazione della colonna della selezione multipla per questa Entità";
    public static final String SWAGGER_FIELD_ENTITY_COLUMN_ENTITY_JCR_NAME = "Attributo che indica l'abilitazione della colonna dell Tipo di Entità per questa Entità";
    public static final String SWAGGER_FIELD_ENTITY_COLUMN_ACTION = "Attributo che indica l'abilitazione della colonna delle Azioni per questa Entità";
    public static final String SWAGGER_FIELD_ENTITY_COLUMN_MATCHING_SEARCH = "Attributo che indica l'abilitazione della colonna del Riscontro della ricerca per questa Entità";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_ORDER = "Ordine del Componente";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_NAME = "Nome del Componente";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_LABEL_MULTILINGUAL = "Label multilingua del Componente";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TYPE = "Tipologia di property";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_MULTIPLICITY = "Moltiplicità del Componente";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_SEARCHABLE = "Attributo che indica se la Proprietà è tra quelle che possono essere ricercate";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_ORDER = "Ordine del Componente quando è visualizzata in una tabella";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_TYPE = "Tipo del Componente quando è visualizzata in una tabella";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_SORTABLE = "Attributo che indica l'ordinabilità del Componente quando è visualizzata in una tabella";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_VISIBLE = "Attributo che indica la visibilità del Componente in una tabella";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_HIDDEN = "Attributo che indica la nascondibilità del Componente quando è visualizzata in una tabella";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_ENTITY_TABLE_COLUMN = "Attributo che indica la presenza del Componente quando è visualizzata in una tabella di Entità";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_LOOKUP_TABLE_COLUMN = "Attributo che indica la presenza del Componente quando è visualizzata in una tabella di Lookup";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_STYLE = "Style del Componente quando è visualizzata in una tabella";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_TABLE_CONFIG_FIXED_POSITION = "Posizione fissata del Componente quando è visualizzata in una tabella";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_FORM_CONFIG_TYPE = "Tipo del Componente quando è visualizzata in una form";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_FORM_CONFIG_ADDITIONAL_DATA = "Attributo che indica eventuali dati aggiuntivi del Componente quando è visualizzata in una form";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_FORM_CONFIG_VALIDATOR = "Validatori del Componente quando è visualizzata in una form";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_FORM_CONFIG_STYLE = "Style del Componente quando è visualizzata in una form";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_FORM_CONFIG_LABEL_MULTILINGUAL = "Label multilingua del Componente quando è visualizzata in una form";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_FORM_CONFIG_PLACEHOLDER_MULTILINGUAL = "Placeholder multilingua del Componente quando è visualizzata in una form";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_FORM_CONFIG_CHANGE_EVENT_LISTENER_CODE = "Codice Javascript da eseguire dopo il popolamento del campo della Form";
    public static final String SWAGGER_FIELD_ENTITY_FIELDSET_NAME = "Nome del raggruppamento dei Componenti";
    public static final String SWAGGER_FIELD_ENTITY_FIELDSET_LABEL_MULTILINGUAL = "Label multilingua del raggruppamento dei Componenti";
    public static final String SWAGGER_FIELD_ENTITY_FIELDSET = "Elenco di Raggruppamenti associate all'Entità";
    public static final String SWAGGER_FIELD_ENTITY_FIELDSET_COMPONENTS = "Elenco di Componenti associati al raggruppamento";
    public static final String SWAGGER_FIELD_ENTITY_FIELDSET_ORDER = "Ordine del Componente quando è visualizzata in un raggruppamento";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_TYPE = "Tipo di Componenti descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_AVAILABLE_VALUE_TYPE = "Tipo di valori disponibili per il Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_AVAILABLE_VALUE_STRING = "Valori disponibili per il Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_MAX_LENGHTUE_STRING = "Massima lunghezza del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_DECIMAL_DIGITS = "Cifre decimali visualizzate nel Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_MIN_VALUE = "Minimo valore del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_MAX_VALUE = "Massimo valore del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_ROWS = "Numero di righe per la visualizzazione del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_COLS = "Numero di colonne per la visualizzazione del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_RICHTEXT_CONTROLS = "Controlli attivi per il campo richtext del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_MIN_QUERY_LENGTH = "Lunghezza minima della query per i campi con autocompletamento del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_DATE_PATTER = "Formato della data del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_MAP_HEIGHT = "Altezza della mappa del Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_CUSTOM_MARKER_ICON_URL = "Puntatore personalizzato per il Componente descritto nel Widget";
    public static final String SWAGGER_FIELD_ENTITY_COMPONENT_WIDGET_ENABLE_URL_TO_MARKER = "Abilitazione link sul Componente descritto nel Widget";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_GET_ENTITY = "Entità identificata";
    public static final String SWAGGER_GET_ALL_ASSETS = "Documenti identificati";
    public static final String SWAGGER_DELETE_ASSET = "Elimina fisicamente il documento identificato";
    public static final String SWAGGER_DELETE_ASSET_VERSION = "Metodo che cancella una determinata versione di un documento";
    public static final String SWAGGER_RESTORE_ASSET_VERSION = "Metodo che ripristina una determinata versione di un documento";
    public static final String SWAGGER_UPDATE_ASSET_VERSION = "Metodo che crea una nuova versione di un documento";
    public static final String SWAGGER_DELETE_ASSET_MULTI = "Elimina fisicamente i documenti identificati";
    public static final String SWAGGER_SEARCH_ENTITY = "Elenco delle Entità individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_ENTITY = "Elenco paginato delle Entità individuati in base ai parametri valorizzati";
    public static final String SWAGGER_DELETE_TAG = "Elimina fisicamente il Tag identificato";
    public static final String SWAGGER_SAVE_TAG = "Salva un nuovo Tag per un Determinato Utente";
    public static final String SWAGGER_SAVE_TAG_ITEM = "Metodo che crea un nuovo Tag e lo associa all'Item scelto per quell utente";
    public static final String SWAGGER_SAVE_ASSET = "Metodo che crea un nuovo Documento";
    public static final String SWAGGER_GET_DOWNLOAD_FILE = "Metodo che scarica un documento temporaneo nel Framework";
    public static final String SWAGGER_GET_ITEM_BY_JCR_UUID = "Metodo utilizzato per recuperare un Item in un formato accettabile per la GUI tramite il suo identificativo";
    public static final String SWAGGER_GET_NEW_ITEM_ACTION = "Metodo utilizzato per recuperare le Azioni e i Permessi disponibili nella creazioni di un nuovo Item";
    public static final String SWAGGER_SYNC_CONFIG = "Effettua la sincronizzazione della configurazione con il Framework";
    public static final String SWAGGER_GET_CHART_PROFILE = "Metodo per recuperare i dati necessari per il grafico rigurdanti le mie attività";
    public static final String SWAGGER_GET_ALL_ENTITY_TYPE_DEFINITION = "Metodo per recuperare l'elenco di tutte le definizioni di entità";
    public static final String SWAGGER_GET_ENTITY_TYPE_DEFINITION_BY_JCRUUID = "Metodo per recuperare una definizione di entità tramite il suo identificativo";
    public static final String SWAGGER_PUT_ENTITY_TYPE_DEFINITION_BY_JCRUUID = "Metodo per aggiornare una definizione di entità tramite il suo identificativo";
    public static final String SWAGGER_GET_CHART_OTHER_PEOPLE = "Metodo per recuperare i dati necessari per il grafico rigurdanti le attività degli altri colleghi";
    public static final String SWAGGER_SEARCH_ITEMS = "Metodo utilizzato per recuperate un elenco di Item in un formato accettabile per la GUI";
    public static final String SWAGGER_GET_ITEMS_VERSIONS = "Metodo utilizzato per reuperare l'elenco di versioni dell'Item";
    public static final String SWAGGER_GET_TAGS_BY_USER = "Elenco dei Tag individuati in base all'Utente";
    public static final String SWAGGER_GET_TAG_PROFILE_ITEM = "Metodo per recuperare i tag inseriti a un Item da un determinato Profilo";
    public static final String SWAGGER_PUT_TAG_PROFILE_ITEM = "Metodo per inserire un tag a un Item per un determinato Profilo";
    public static final String SWAGGER_REMOVE_TAG = "Metodo per rimuovere un tag già esistente da un Item";
    public static final String SWAGGER_RUN_ACTION = "Esegui un'Azione Singola o Multipla";
    public static final String SWAGGER_RUN_ACTION_DETAIL = "Esegui un'Azione Singola nel dettaglio dell'Item";
    public static final String SWAGGER_RUN_RULE = "Esegui una Rule";
    public static final String SWAGGER_GET_NOTES_AND_ATTACHMENTS_BY_ITEM_AND_USER = "Metodo che recupera le note e gli allegati associati a un Item per un determinato Utente";
    public static final String SWAGGER_SAVE_NOTE = "Metodo che aggiunge una nuova nota a un Item per un determinato Utente";
    public static final String SWAGGER_SAVE_ATTACHMENT = "Metodo che aggiunge un nuovo allegato a un Item per un determinato Utente";
    public static final String SWAGGER_REMOVE_NOTE = "Metodo che rimuove una nota da un Item";
    public static final String SWAGGER_DELETE_ATTACHMENT = "Metodo che rimuove un allegato da un Item";
    public static final String SWAGGER_GET_RELATED_ITEM = "Metodo per recuperare i RelatedItem";
    public static final String SWAGGER_GET_WORKFLOW_IMAGE = "Recupera l'immagine del workflow di un Item";
    public static final String SWAGGER_SEARCH_ITEMS_WEAKREFERENCE = "Ricera gli Item disponibili per una weakreference";
    public static final String SWAGGER_GET_ENTITY_BY_NAME_AND_ID_OWNER_FOR_USER_PROFILE = "Metodo per recuperare la configurazione di un Entita individuata, personalizzata (visibilita colonne) per Profilo Utente";
    public static final String SWAGGER_GET_COMBO_AVAILABLE_VALUES = "Metodo che recupera i valori disponibili di una combobox per una determinata Proprietà";
    public static final String SWAGGER_ADD_FAVORITE = "Metodo che aggiunge un item ai Preferiti";
    public static final String SWAGGER_REMOVE_FAVORITE = "Metodo che rimuove un item dai Preferiti";
    public static final String SWAGGER_GET_COLLABORATORS = "Metodo che recupera tutti i collaboratori di un Item";
    public static final String SWAGGER_ADD_COLLABORATOR = "Metodo che aggiunge un nuovo collaboratore a un Item";
    public static final String SWAGGER_REMOVE_COLLABORATOR = "Metodo che rimuove un collaboratore da un Item";
    public static final String SWAGGER_GET_ENTITIES_CUSTOM_DEFINITION = "Metodo che recupera la lista delle entità custom";
    public static final String SWAGGER_GET_ENTITIES_PROFILE_CUSTOM_DEFINITION = "Metodo che recupera la lista delle entità custom in base ai permessi di visualizzazione del profilo";
    public static final String SWAGGER_GET_ALL_NOTES = "Metodo che restituisce tutte le note visibili dal profilo loggato in base ai filtri impostati";
    public static final String SWAGGER_COUNT_ALL_NOTES = "Metodo che conta tutte le note visibili dal profilo loggato in base ai filtri impostati";
    public static final String SWAGGER_GET_NOTE = "Metodo che restituisce una nota in base all'attributo identificativo";
    public static final String SWAGGER_UPDATE_NOTE = "Metodo che aggiorna una nota in base all'attributo identificativo";
    public static final String SWAGGER_CREATE_NOTE = "Metodo che crea una nota";
    public static final String SWAGGER_DELETE_NOTE = "Metodo che elimina una nota in base all'attributo identificativo";
    public static final String SWAGGER_SEARCH_ITEMS_NOTE = "Metodo che recupera la lista paginata di items associabili alla nota";
    public static final String SWAGGER_NOTE_ADD_PINNED = "Metodo che fissa una nota";
    public static final String SWAGGER_NOTE_REMOVE_PINNED = "Metodo che non fissa una nota";
    public static final String SWAGGER_GET_COUNT_ENTITY = "Metodo che ritorna il numero totale delle Entità";
    public static final String SWAGGER_GET_LIST_ENTITY_ACTIONS = "Retrieves the list of available entity actions";
    public static final String SWAGGER_METHOD_EXECUTE_ENTITY_ACTIONS = "Execute an entity action";
}
