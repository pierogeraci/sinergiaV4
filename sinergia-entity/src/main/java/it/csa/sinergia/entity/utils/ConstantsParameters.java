package it.csa.sinergia.entity.utils;

import java.util.Arrays;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public class ConstantsParameters {

    public static final String MS_NAME = "sinergia-entity";
    public static final String SEARCH_TYPE_ASC = "ASC";
    public static final String SEARCH_TYPE_DESC = "DESC";
    public static final String ID = "id";

    // Colonne a cui impostare il flag Visible a true nella configurazione della tabella per SinergiaEntity
    public static final List<String> PROPERTIES_ZOON_ENTITY_VISIBLE_TABLE = Arrays.asList("title", "creationDate", "lastModified", "subtitle");

    // Dati di default delle Enità
    public static final String WIDGET_COLOR = "#757575";
    public static final String ENTITY_ICON_PERSON_OUTLINE = "person_outline";
    public static final String ENTITY_ICON_GROUP = "group";
    public static final String ENTITY_ICON_INFO = "info";
    public static final String ENTITY_ICON_RESTORE = "restore";
    public static final String ENTITY_ICON_STAR = "star";
    public static final String ENTITY_ICON_RULE = "rule";
    // Mapping - Nomi delle Proprietà aggiungti di Default
    public static final String ITEM_ID = "itemId";
    public static final String JCR_TOKEN = "jcrToken";
    public static final String PROPERTY_DATA = "data";
    public static final String PROPERTY_TITLE = "title";
    public static final String PROPERTY_ENTITY_JCR_NAME = "entityName";
    public static final String PROPERTY_ENTITY_COLOR = "color";
    public static final String PROPERTY_ROLE = "role";
    public static final String PROPERTY_STATE = "state";
    public static final String PROPERTY_ENTRIES = "entries";
    public static final String PROPERTY_USER_NAME = "userName";
    public static final String PROPERTY_PASSWORD = "password";
    public static final String PROPERTY_NOMINATIVE = "nominative";

    // Configurazione - Tipologie di Sincronizzazione dati Documentali
    public static final String ZOON_TYPE_ZOON_ENTITY_AND_CHILD = "0";
    public static final String ZOON_TYPE_WIDGET_ENTITY = "1";
    public static final String ZOON_TYPE_SYSTEM_ENTITY = "2";
    public static final String ZOON_TYPE_ORGANIZATION_ENTITY = "3";
    // Configurazione - DEFAULT per l'Elenco dei Dati (Tabella)
    public static final String DEFAULT_WIDTH_TABLE = "zoon-col-md";
    public static final String DEFAULT_WIDTH_TABLE_TITLE = "zoon-col-lg";
    public static final String DEFAULT_WIDTH_TABLE_STRING = "zoon-col-md";
    public static final String DEFAULT_WIDTH_TABLE_BOOLEAN = "zoon-col-sm";
    public static final String DEFAULT_WIDTH_TABLE_DATE = "zoon-col-md";
    public static final String DEFAULT_WIDTH_TABLE_WEAKREFERENCE = "zoon-col-lg";
    public static final String DEFAULT_FIXED_POSITION_TITLE = "start";
    public static final String DEFAULT_PATH_ZOON_SYSTEM = "/sinergia-system";
    // Configurazione - Tipologia di Proprietà
    public static final String PROPERTY_TYPE_STRUCTURED = "structure";
    public static final String PROPERTY_TYPE_BOOLEAN = "boolean";
    public static final String PROPERTY_TYPE_STRING = "string";
    public static final String PROPERTY_TYPE_DATE = "date";
    public static final String PROPERTY_TYPE_DATETIME = "datetime";
    public static final String PROPERTY_TYPE_TIME = "time";
    public static final String PROPERTY_TYPE_WEAKREFERENCE = "weakreference";
    public static final String PROPERTY_TYPE_VALUE_REFERENCE = "valueReference";
    public static final String PROPERTY_TYPE_LOOKUP_SINGLE = "lookupSingle";
    public static final String PROPERTY_TYPE_LOOKUP_SINGLE_COPY = "lookupSingleCopy";
    public static final String PROPERTY_TYPE_LOOKUP_MULTIPLE= "lookupMultiple";
    public static final String PROPERTY_TYPE_LOOKUP_MULTIPLE_COPY = "lookupMultipleCopy";
    public static final String PROPERTY_TYPE_COMBOBOX = "combobox";
    public static final String PROPERTY_TYPE_LINK = "link";
    public static final String TYPE_PROPERTY = "property";
    public static final String TYPE_STRUCTURED_PROPERTY = "structured-property";
    public static final String ENTITY_USER = "user";
    public static final String ENTITY_PROFILE = "profile";
    public static final String ENTITY_ROLE = "role";
    public static final String ENTITY_ORGANIZATION_GROUP = "organizationGroup";
    public static final String ENTITY_ZOON_ENTITY = "sinergiaEntity";
    public static final String ENTITY_ZOON_DOC = "sinergiaDoc";
    public static final String ENTITY_ROLE_DEFINITION = "roleDefinition";
    public static final String ENTITY_SIMPLE_GROUP = "simpleGroup";
    // Configurazione - Tipologia di componenti
    public static final String COMPONENT_TYPE_PROPERTY = "property";
    public static final String COMPONENT_TYPE_ASSET = "asset";
    public static final String COMPONENT_TYPE_CONTAINED_ENTITY = "containedEntity";
}
