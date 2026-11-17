import {HOME_PATH} from '../../../config/config';
import {SinergiaWidgetEntityComponent} from '../components/sinergia-widget-entity/sinergia-widget-entity.component';
import {SinergiaWidgetNoteComponent} from '../components/sinergia-widget-note/sinergia-widget-note.component';

// variable timer count notification 1 minute
export const COUNT_TIMER = 60000;

export const IMPORTED_ACTIONS_TYPE_PRE_ACTION = 'preAction';
export const IMPORTED_ACTIONS_TYPE_POST_ACTION = 'postAction';
export const IMPORTED_DISABLE_CONDITION = 'disabledIf';
export const IMPORTED_HIDE_CONDITION = 'hiddenIf';
export const IMPORTED_PRE_LOADING = 'preLoadingCode';
export const IMPORTED_ACTIONS_TYPE = [IMPORTED_ACTIONS_TYPE_PRE_ACTION, IMPORTED_ACTIONS_TYPE_POST_ACTION, IMPORTED_DISABLE_CONDITION, IMPORTED_HIDE_CONDITION];

// Default Tab
export const DEFAULT_TAB = {
  id: null,
  name: null,
  labelMultilingual: {it: 'Workplace', en: 'Workplace'},
  path: HOME_PATH,
  panel: undefined
};

// configuration for  the search input dialog
export const ZW_SEARCH_INPUT_DIALOG_CONFIG = {
  id: 'zw-search-input',
  panelClass: 'sinergia-widget-search-input__container',
  position: { left: '15%', top: '56px' },
  hasBackdrop: true,
  ariaLabel: 'SearchInput',
  disableClose: false,
  autoFocus: false
};

// configuration for notifications dialog
export const ZW_NOTIFICATIONS_DIALOG_CONFIG = {
  panelClass: 'sinergia-widget-notifications__container',
  width: '400px',
  maxWidth: 'calc(100vw - 16px)',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  position: { right: '64px', top: '56px' },
  hasBackdrop: true,
  ariaLabel: 'Notifications',
  disableClose: false,
  id: 'zw-notifications'
};

// configuration for profile dialog
export const ZW_PROFILE_DIALOG_CONFIG = {
  id: 'zw-profile',
  panelClass: 'sinergia-widget-profile__container',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  position: {right: '16px', top: '56px'},
  hasBackdrop: true,
  ariaLabel: 'Profile',
  disableClose: false,
  autoFocus: false
};

// configuration for info asset dialog
export const Z_INFO_ASSET_DIALOG_CONFIG = {
  id: 'zw-info-asset',
  panelClass: 'sinergia-widget-info-asset__container',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  hasBackdrop: true,
  ariaLabel: 'InfoAsset',
  disableClose: false,
  autoFocus: false,
  data: {}
};

// configuration for item tags dialog
export const Z_ITEM_TAGS_DIALOG_CONFIG = {
  id: 'zw-item-tag',
  panelClass: 'sinergia-widget-item-tag__container',
  position: {top: "0", left: "0"},
  backdropClass: 'cdk-overlay-transparent-backdrop',
  hasBackdrop: true,
  ariaLabel: 'ItemTag',
  disableClose: false,
  autoFocus: false,
  data: {}
};

// add new tag in setting
export const ZW_ADD_TAG_DIALOG_CONFIG = {
  id: 'zw-add-tag',
  panelClass: 'zs-dialog-width--s',
  hasBackdrop: true,
  ariaLabel: 'AddTag',
  disableClose: false,
  autoFocus: false,
  data: {}
};


// configuration for workflow status chart dialog
export const Z_INFO_WORKFLOW_CHART_DIALOG_CONFIG = {
  id: 'zw-workflow_chart',
  panelClass: 'sinergia-widget-workflow-chart__container',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  hasBackdrop: true,
  ariaLabel: 'WorkflowChart',
  disableClose: false,
  autoFocus: false,
  data: {}
};

// configuration for workflow status chart dialog
export const Z_ITEM_CREATE_NEW_NOTE_DIALOG_CONFIG = {
  id: 'zw-create-new-note-',
  panelClass: 'sinergia-widget-item-create-new-note__container',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  position: {right: '16px', bottom: '0px'},
  hasBackdrop: false,
  ariaLabel: 'CreateNewNote',
  disableClose: false,
  autoFocus: false
};


// configuration for info asset dialog
export const Z_CHANGE_PROFILE_DIALOG_CONFIG = {
  id: 'zw-change-profile',
  panelClass: 'sinergia-widget-change-profile__container',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  position: {left: '70px', top: '350px'},
  hasBackdrop: true,
  ariaLabel: 'ChangeProfile',
  disableClose: false,
  autoFocus: false
};

// configuration for assign collaborators
export const Z_ITEM_ASSIGN_COLLABORATOR_DIALOG_CONFIG = {
  id: 'zw-item-assign-collaborator',
  panelClass: 'sinergia-widget-item-assign-collaborator__container',
  // position: {right: '24px', top: '260px'},
  backdropClass: 'cdk-overlay-transparent-backdrop',
  hasBackdrop: true,
  ariaLabel: 'ItemAssignCollaborator',
  disableClose: false,
  autoFocus: false,
  data: {}
};

// configuration for profile dialog
export const ZW_APP_LIST_CONFIG = {
  id: 'zw-appList',
  panelClass: 'sinergia-widget-app-list__container',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  position: {left: '8px', top: '96px'},
  hasBackdrop: true,
  ariaLabel: 'appList',
  disableClose: false,
  autoFocus: false,
  data: {}
};

// configuration for app laucher
export const ZW_APP_LAUNCHER_DIALOG_CONFIG = {
  id: 'zw-apps-launcher',
  panelClass: 'zs-dialog-width--m',
  hasBackdrop: true,
  ariaLabel: 'AppLauncher',
  disableClose: false,
  autoFocus: false,
  data: {}
};

// Config for entityName column
export const ZW_WIDGET_ENTITY_NAME_COL_CONFIG = {
  id: null,
  name: 'entityLabelMultilingual',
  labelMultilingual: {it: 'Entità', en: 'Entity'},
  hidden: '0',
  sortable: '0',
  fixedPosition: 'start',
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-md',
  type: 'entityLabelMultilingual',
  order: 0
};

// Config for matchingSearch column
export const ZW_WIDGET_MATCHING_SEARCH_COL_CONFIG = {
  id: null,
  name: 'matchingSearch',
  labelMultilingual: {it: 'Trovato in', en: 'Found in'},
  hidden: '0',
  sortable: '0',
  fixedPosition: 'start',
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-md',
  type: 'matchingSearch',
  order: 0
};

// Config for favorite column
export const ZW_ENTITY_FAVORITE_COL_CONFIG = {
  id: null,
  name: 'favorite',
  labelMultilingual: null,
  hidden:  '0',
  sortable: null,
  fixedPosition: 'start',
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-es',
  type: 'favorite',
  order: 2
};

// Config for common actions column
export const ZW_ENTITY_COMMON_ACTIONS_COL_CONFIG = {
  id: null,
  name: 'multipleSelection',
  labelMultilingual: null,
  hidden: '0',
  sortable: null,
  fixedPosition: 'start',
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-es',
  type: 'checkbox',
  order: 1
};

// Config for entity action column
export const ZW_ENTITY_ACTIONS_COL_CONFIG = {
  id: null,
  name: 'actions',
  labelMultilingual: {it: 'Azioni', en: 'Actions'},
  hidden: '0',
  sortable: null,
  fixedPosition: 'end',
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-actions',
  type: 'commonActions',
  order: 1000
};

// Colonna «Apri» sempre presente su ogni riga, indipendente dal campo scelto per il link
export const ZW_ENTITY_OPEN_COL_CONFIG = {
  id: null,
  name: 'openItem',
  labelMultilingual: {it: '', en: ''},
  hidden: '0',
  sortable: null,
  fixedPosition: 'end',
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-xs',
  type: 'openItem',
  order: 1001
};

// Config for actionIcon, actionButton colum (common for all tables)
export const ZW_COMMON_ACTIONS_ICON_BUTTON_COL_CONFIG = {
  name: null,
  labelMultilingual: null,
  tooltipMultilingual: null,
  persistent: true,
  sortable: false,
  fixedPosition: 'end',
  style: 'sinergia-col-es',
  type: null,
  viewed: true,
  icon: null,
  color: null
};

// Config for asset multiple selection column
export const ZW_ASSET_COMMON_ACTIONS_COL_CONFIG = {
  key: 'multipleSelection',
  labelMultilingual: null,
  persistent: true,
  sortable: false,
  sticky: 'start',
  style: 'sinergia-col-md',
  type: 'checkbox',
  viewed: true
};

// Config for assign collaborator - profile assigned (common for all tables)
export const ZW_ASSIGN_COLLABORATOR_PROFILE_TO_SHARED_COL_CONFIG = {
  name: 'profileToShare',
  labelMultilingual: {it: 'Chi ha l\'accesso', en: 'Who has access'},
  hidden: '0',
  sortable: null,
  fixedPosition: null,
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-md',
  type: 'profileToShare',
  order: 1
};

// Config for assign collaborator - permission (common for all tables)
export const ZW_ASSIGN_COLLABORATOR_PERMISSION_COL_CONFIG = {
  name: 'permission',
  labelMultilingual: {it: 'Permessi', en: 'Permissions'},
  hidden: '0',
  sortable: null,
  fixedPosition: null,
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-md',
  type: 'permission',
  order: 1
};

// Config for assign collaborator - profile shared (common for all tables)
export const ZW_ASSIGN_COLLABORATOR_PROFILE_SOURCE_COL_CONFIG = {
  name: 'profileSource',
  labelMultilingual: {it: 'Chi ha condiviso ', en: 'Who shared'},
  hidden: '0',
  sortable: null,
  fixedPosition: null,
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-md',
  type: 'profileSource',
  order: 1
};

// Config for lookup action column
export const ZW_LOOKUP_ACTIONS_COL_CONFIG = {
  id: null,
  name: 'actions',
  labelMultilingual: {it: 'Azioni', en: 'Actions'},
  hidden: '0',
  sortable: null,
  fixedPosition: 'end',
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-md',
  type: 'commonActions',
  order: 1000
};


// configuration for item header form
export const ITEM_HEADER_FIELDS = ['title'];

// configuration for additional date filter in advanced search
export const ADDITIONAL_DATE_FILTER = {
  labelMultilingual: {it: 'Tra', en: 'Between'},
  fields: [
    {
      key: 'date_from',
      name: 'date_from', // TODO eliminare property key anche all'interfaccia (per tutti i filtri)
      operator: '=ge=',
      permissions: {writable: true},
      type: 'datetime',
      entityComponentFormConfig: {
        id: 1140,
        order: 3,
        type: 'datetime',
        style: 'col-xs-4 col-sm-4 col-md-4 col-lg-4',
        labelMultilingual: {it: 'Da', en: 'From'},
        placeholderMultilingual: {
          it: 'null',
          en: 'null'
        },
        changeEventListenerCode: null,
        validator: null,
        additionalData: ''
      },
      entityComponentWidget: {
        id: 9535,
        type: 'datetime',
        availableValuesType: null,
        availableValuesString: null,
        maxLength: null,
        decimalDigits: null,
        minValue: null,
        maxValue: null,
        rows: null,
        cols: null,
        richtextControls: null,
        minQueryLengthForAutocomplete: null,
        datePattern: 'L',
        mapHeight: null,
        customMarkerIconUrl: null,
        enablePathToMarker: '0'
      }
    },
    {
      key: 'date_to',
      name: 'date_to', // TODO eliminare property key anche all'interfaccia (per tutti i filtri)
      operator: '=le=',
      permissions: {writable: true},
      type: 'datetime',
      entityComponentFormConfig: {
        id: 1140,
        order: 3,
        type: 'datetime',
        style: 'col-xs-4 col-sm-4 col-md-4 col-lg-4',
        labelMultilingual: {it: 'A', en: 'To'},
        placeholderMultilingual: {
          it: 'null',
          en: 'null'
        },
        changeEventListenerCode: null,
        validator: null,
        additionalData: ''
      },
      entityComponentWidget: {
        id: 9535,
        type: 'datetime',
        availableValuesType: null,
        availableValuesString: null,
        maxLength: null,
        decimalDigits: null,
        minValue: null,
        maxValue: null,
        rows: null,
        cols: null,
        richtextControls: null,
        minQueryLengthForAutocomplete: null,
        datePattern: 'L',
        mapHeight: null,
        customMarkerIconUrl: null,
        enablePathToMarker: '0'
      }
    }
  ]
};

export const COND_SEARCH_MULTILINGUAL = {
  '==': {it: ' = ', en: ' = '},
  '!=': {it: ' != ', en: ' != '},
  '=gt=': {it: ' > ', en: ' > '},
  '=ge=': {it: ' >= ', en: ' >= '},
  '=le=': {it: ' <= ', en: ' <= ' },
  '=lt=': {it: ' < ', en: ' < ' },
  '=*=': {it: ' contiene ', en: ' contains ' },
  '=!*=': {it: ' non contiene ', en: ' not contains ' },
  '=gle=': {it: ' fra ', en: ' between ' }
};

export const TODO_CHART_OPTIONS = {
    title: '',
    theme: 'material',
    isStacked: true,
    hAxis: {
      title: '',
      minValue: 0,
      textPosition: 'none',
      baselineColor: 'transparent',
      gridlines: {count: 0, color: 'transparent'}
    },
    vAxis: {
      title: '',
      minValue: 0,
      textPosition: 'none',
      baselineColor: 'transparent',
      gridlines: {count: 0, color: 'transparent'}
    },
    height: '150',
    width: '100%',
    series: [],
    legend: {position: 'bottom', alignment: 'center'},
    tooltip : {trigger: 'tooltip_action'},
    chartArea: {left: 5, top: 0, bottom: 20, right: 5,  height: '100%'}
  };

// name entity for search
export const NAME_ENTITY_SEARCH_RESULT = 'searchResults';

// constant for value of Subject Overlay
export const SEARCH_ACTION = 'searchAction';

// message for count records found in header entity
export const SINERGIA_ENTITY_HEADER_RECORDS_FOUND = {
  it: 'Record visualizzati:',
  en: 'Records displayed:'
};

// message for view order by column in header entity
export const SINERGIA_ENTITY_HEADER_ORDER_BY_APPLIED = {
  it: 'Ordinato secondo: ',
  en: 'Order by: '
};

// message for filters applied in header entity
export const SINERGIA_ENTITY_HEADER_FILTERS_APPLIED = {
  it: 'Filtri applicati: ',
  en: 'Filters applied: '
};

// message for view order by column in header entity
export const SINERGIA_ENTITY_HEADER_GENERAL_APPLIED = {
  it: 'Ricercato per: ',
  en: 'Search: '
};

// message for view generalEntity  in header entity
export const SINERGIA_ENTITY_HEADER_GENERALENTITY_APPLIED = {
  it: 'Testo Libero: ',
  en: 'Free text: '
};

// message for view custom in header entity
export const SINERGIA_ENTITY_HEADER_CUSTOM_APPLIED = {
  it: 'Filtri personali: ',
  en: 'Custom filters: '
};

// system entities to ignore, for which we only need the configuration
export const SINERGIA_PATH_SYSTEM_ENTITY = '/sinergia-system';

// name entity for sinergiaDoc (system entity)
export const NAME_ENTITY_SINERGIADOC_SYSTEM = 'sinergiaDoc';

// name permission for sinergiaDoc
export const NAME_PERMISSION_SINERGIADOC_SYSTEM = 'sinergiaDocs';

// name permission for structuredNotes
export const NAME_PERMISSION_NOTES_SYSTEM = 'sinergiaNote';

// name permission for structuredFiles
export const NAME_PERMISSION_ATTACHMENT_SYSTEM = 'sinergiaAttachment';

// name permission for sinergiaDoc
export const NAME_PERMISSION_TAG_SYSTEM = 'tag';

// number of characters for enable mat-icon search (input search)
export const MIN_INPUT_SEARCH_LENGTH = 1;

// array of filters permanent for entities
export const SINERGIA_ENTITIES_FILTERS_PERMANENT = ['item'];

// value of default value filter
export const SINERGIA_FILTER_SELECT_DEFAULT_VALUE = '0';

// constant for generalEntity filter
export const GENERAL_ENTITY_FILTER = 'generalEntity';

// velue of type for general tag filter
export const SINERGIA_FILTER_GENERAL_TAG_TYPE = 'generalTAG';

// value type for general asset filter
export const SINERGIA_FILTER_GENERAL_ASSET_TYPE = 'generalASSET';

// value of history periods for item's history
export const SINERGIA_ITEM_HISTORIES_PERIODS_DEFAULTS = [
  {today: {it: 'Oggi', en: 'Today'}},
  {yesterday: {it: '1 giorno fa', en: '1 day ago'}},
  {last_3_days: {it: '3 giorni fa', en: '3 days ago'}},
  {last_week: {it: '1 settimana fa', en: '1 week ago'}},
  {last_month: {it: '1 mese fa', en: '1 month ago'}},
  {last_6_month: {it: '6 mesi fa', en: '6 months ago'}},
  {last_year: {it: '1 anno fa', en: '1 year ago'}},
  {less_recent: {it: 'Oltre un anno', en: 'Over one year'}}
];

// configuration for new note form
export const NEW_NOTE_FIELDS = [
  {
    entityComponentWidget: {type: 'textbox'},
    entityComponentFormConfig: {
      validator: 'required',
      placeholderMultilingual: {
        it: 'Titolo',
        en: 'Title'
      }
    },
    labelMultilingual: {it: 'Titolo', en: 'Title'},
    name: 'title',
    permissions: {writable: true},
    floatLabel: 'never'
  },
  {
    entityComponentWidget: {type: 'ckeditor'},
    entityComponentFormConfig: {validator: null},
    labelMultilingual: {it: 'Aggiungi nota', en: 'Add note'},
    name: 'description',
    permissions: {writable: true}
  }
];

// configuration for new custom filter form
export const NEW_CUSTOM_FILTER_FIELDS = [
  {
    type: 'string',
    name: 'entityProp',
    entityComponentTableConfig: {labelMultilingual: {it: 'Colonna', en: 'Column'}, validators: ['required']},
    entityComponentFormConfig: {labelMultilingual: {it: 'Colonna', en: 'Column'}, validator: 'required', placeholderMultilingual: {it: 'Colonna', en: 'Column'}},
    entityComponentWidget: {type: 'combobox'},
    permissions: {writable: true, visible: true}
  },
  {
    type: 'string',
    name: 'operator',
    entityComponentTableConfig: {labelMultilingual: {it: 'Operatore', en: 'Operator'}, validators: ['required']},
    entityComponentFormConfig: {labelMultilingual: {it: 'Operatore', en: 'Operator'}, validator: 'required', placeholderMultilingual: {it: 'Operatore', en: 'Operator'}},
    entityComponentWidget: {type: 'combobox'},
    permissions: {writable: true, visible: true}
  },
  {
    type: 'string',
    name: 'firstValue',
    entityComponentTableConfig: {labelMultilingual: {it: 'Valore', en: 'Value'}, validators: ['required']},
    entityComponentFormConfig: {labelMultilingual: {it: 'Valore', en: 'Value'}, validator: 'required', placeholderMultilingual: {it: 'Valore', en: 'Value'}},
    entityComponentWidget: {type: 'textbox'},
    permissions: {writable: true, visible: false}
  },
  {
    type: 'string',
    name: 'secondValue',
    entityComponentTableConfig: {labelMultilingual: {it: 'Valore', en: 'Value'}, validators: ['required']},
    entityComponentFormConfig: {labelMultilingual: {it: 'Valore', en: 'Value'}, validator: null, placeholderMultilingual: {it: 'Valore', en: 'Value'}},
    entityComponentWidget: {type: 'textbox'},
    permissions: {writable: true, visible: false}
  }
];

// customFilterComboboxOprionsList
export const CUSTOM_FILTER_OPTIONS_LISTS = {
  operator: [
    {
      name: '==',
      entityComponentTableConfig: {labelMultilingual: {it: 'Uguale', en: 'Equal To'}},
      types: ['string', 'datetime', 'weakreference', 'boolean', 'long', 'double']
    },
    {
      name: '!=',
      entityComponentTableConfig: {labelMultilingual: {it: 'Diverso', en: 'Not Equal To'}},
      types: ['string', 'datetime', 'weakreference', 'boolean', 'long', 'double']
    },
    {
      name: '=gt=',
      entityComponentTableConfig: {labelMultilingual: {it: 'Maggiore', en: 'Greater Than'}},
      types: ['datetime', 'long', 'double']
    },
    {
      name: '=ge=',
      entityComponentTableConfig: {labelMultilingual: {it: 'Maggiore o uguale', en: 'Greater Or Equal To'}},
      types: ['datetime', 'long', 'double']
    },
    {
      name: '=lt=',
      entityComponentTableConfig: {labelMultilingual: {it: 'Minore', en: 'Less Than'}},
      types: ['datetime', 'long', 'double']
    },
    {
      name: '=le=',
      entityComponentTableConfig: {labelMultilingual: {it: 'Minore O Uguale', en: 'Less Or Equal To'}},
      types: ['datetime', 'long', 'double']
    },
    {
      name: '=gle=',
      entityComponentTableConfig: {labelMultilingual: {it: 'Fra', en: 'Between'}},
      types: ['datetime', 'long', 'double']
    },
    {
      name: '=*=',
      entityComponentTableConfig: {labelMultilingual: {it: 'Contiene', en: 'Contains'}},
      types: ['string', 'weakreference']
    },
    {
      name: '=!*=',
      entityComponentTableConfig: {labelMultilingual: {it: 'Non contiene', en: 'Not contains'}},
      types: ['string', 'weakreference']
    }
  ]
};

// Valori della combobox per il filtro di tipo boolean
export const BOOLEAN_FILTER_COMBOBOX = [
  {
    key: 'true',
    labelMultilingual: {it: 'true', en: 'true'}
  },
  {
    key: 'false',
    labelMultilingual: {it: 'false', en: 'false'}
  }
];

// const for label in header entity
export const LABEL_FILTER_APPLIED_UPDATE = {
  it: 'Aggiornato: ',
  en: 'Updated: '
};

// const for label in header entity
export const LABEL_FILTER_APPLIED_SEC_AGO = {
  it: ' sec fa',
  en: ' sec ago'
};

// const for label in header entity
export const LABEL_FILTER_APPLIED_MIN_AGO = {
  it: ' min fa',
  en: ' min ago'
};

// const for label in header entity
export const LABEL_FILTER_APPLIED_HOUR_AGO = {
  it: ' ore fa',
  en: ' hours ago'
};

export const ERROR_MESSAGE_DELETE_MULTI_ASSET_NO_PERMISSION = {
  it: 'Non si hanno i permessi per eliminare nessuno dei documenti selezionati.',
  en: 'You do not have permission to delete any of the selected documents.'
};

export const WARNING_MESSAGE_DELETE_MULTI_ASSET = {
  it: 'Non è possibile effettuare l\'azione su tutti gli asset selezionati.',
  en: 'It is not possible to perform the action on all selected assets.'
};

export const ERROR_MESSAGE_CREATE_NEW_LOOKUP = {
  it: 'Operazione non consentita in questo contesto.',
  en: 'Operation not allowed in this context.'
};

export const ADVANCED_SEARCH_LOOKUP = {
  name: 'searchLookup',
  labelMultilingual: {
    it: 'Ricerca avanzata',
    en: 'Advanced search '
  },
  entityName: null
};

// form config assign collaborator
export const ASSIGN_COLLABORATOR_FORM_CONFIG = [
  {
    name: 'collaborator_profileToShare',
    filters: null,
    labelMultilingual: {
      it: 'Aggiungi Profili',
      en: 'Add Profiles'
    },
    componentType: 'property',
    type: 'weakreference',
    multeplicity: 100000,
    entityComponentRelated: null,
    entityComponentTableConfig: null,
    entityComponentFormConfig: {
      type: 'weakreference',
      style: 'col-xs-12 col-sm-12 col-md-8 col-lg-8',
      labelMultilingual: {
        it: 'Aggiungi Profili',
        en: 'Add Profiles'
      },
      placeholderMultilingual: {
        it: 'Aggiungi Profili',
        en: 'Add Profiles'
      },
      validator: null
    },
    entityComponentWidget: {
      type: 'lookupSingle'
    },
    permissions: {
      addable: true,
      removable: true,
      visible: true,
      writable: true
    },
    additionalFieldsConfig: {
      hiddenAdvancedSearchAction: true,
      hiddenCreateAction: true
    }
  },
  {
    name: 'permission',
    labelMultilingual: {
      it: 'Azioni',
      en: 'Actions'
    },
    componentType: 'property',
    type: 'string',
    multeplicity: 1,
    entityComponentRelated: null,
    entityComponentTableConfig: null,
    entityComponentFormConfig: {
      type: 'string',
      style: 'col-xs-12 col-sm-12 col-md-4 col-lg-4',
      labelMultilingual: {
        it: 'Azioni',
        en: 'Actions'
      },
      placeholderMultilingual: {
        it: 'Azioni',
        en: 'Actions'
      },
      valuesFromList: '1',
      validator: null
    },
    entityComponentWidget: {
      type: 'combobox'
    },
    permissions: {
      addable: false,
      removable: false,
      visible: true,
      writable: true
    },
    additionalFieldsConfig: {
      optionsList: [
        {
          key: 'read',
          value: {it: 'Vista', en: 'View'},
          icon: 'visibility',
          disabled: false
        },
        {
          key: 'modify',
          value: {it: 'Modifica', en: 'Modify'},
          icon: 'create',
          disabled: false
        }
      ]
    }
  },
  {
    name: 'text',
    labelMultilingual: {
      it: 'Aggiungi nota',
      en: 'Add note'
    },
    componentType: 'property',
    type: 'string',
    multeplicity: 1,
    entityComponentRelated: null,
    entityComponentTableConfig: null,
    entityComponentFormConfig: {
      type: 'string',
      style: 'col-xs-12 col-sm-12 col-md-12 col-lg-12 mt-5',
      labelMultilingual: {
        it: 'Aggiungi nota',
        en: 'Add note'
      },
      placeholderMultilingual: {
        it: 'Aggiungi nota',
        en: 'Add note'
      },
      validator: null
    },
    entityComponentWidget: {
      type: 'textarea'
    },
    permissions: {
      addable: false,
      removable: false,
      visible: true,
      writable: true
    }
  },
  {
    name: 'notify',
    labelMultilingual: {
      it: 'Invia email',
      en: 'Send mail'
    },
    componentType: 'property',
    type: 'boolean',
    multeplicity: 1,
    entityComponentRelated: null,
    entityComponentTableConfig: null,
    entityComponentFormConfig: {
      type: 'checkbox',
      style: 'col-xs-4 col-sm-4 col-md-4 col-lg-4',
      labelMultilingual: {
        it: 'Invia email',
        en: 'Send mail'
      },
      placeholderMultilingual: {
        it: 'Invia email',
        en: 'Send mail'
      },
      validator: null
    },
    entityComponentWidget: {
      type: 'checkbox'
    },
    permissions: {
      addable: false,
      removable: false,
      visible: true,
      writable: true
    }
  }
];

// const for action create new item
export const CREATE_NEW_ACTION = {
    icon: 'add',
    labelMultilingual: {it: 'Nuovo', en: 'New'},
    jcrRoute: '/create'
  };


// const for type of entity (required to set the navigation). Types currently managed 'entity', 'note'.
export const TYPE_ENTITY = {
  entity: {
    component: SinergiaWidgetEntityComponent
  },
  note: {
    component: SinergiaWidgetNoteComponent
  }
};

// constant datepattern value to display date only
export const ONLY_VIEW_DATE = 'L';

// error message unsupported size note file
export const ERROR_MESSAGE_SIZE_NOTES_ACCEPTED = {
  it: 'Si prega di inserire file con dimensione massima 25MB.',
  en: 'Please insert files with a maximum size of 25MB.'
}

// max size note attach 25MB
export const MAX_SIZE_NOTE = 26214400;
