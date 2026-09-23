import {IEntitysFilters, SnackbarPositionTypes} from '../models';

/** Version */
export const ZOON_CLIENT_UI_VERSION = '1.0.0';

export const ZOON_MOCK_PATH = 'mock/api';

/**
 * Default Paths of Zoon Client Module
 */
/** Partial routes */
export const ROOT_PATH = '';
export const AUTH_PATH = 'authentication';
export const LOGIN_PATH = 'login';
export const SIGN_IN_PATH = 'sign-in';
export const RECOVERY_PASSW = 'recovery-password';
export const CHANGE_PASSW_PATH = 'change-password';
export const HOME_PATH = 'workplace';
export const SETTINGS_PATH = 'settings';
export const ITEM_PATH = 'item';
export const ITEM_DETAILS  = 'item-details';
export const ASSET_PREVIEW_PATH = 'item/asset_preview';
export const LOOKUP_ADVANCED_SEARCH_PATH = 'item/lookup-advanced-search';
export const LOOKUP_CREATE_NEW_PATH = 'item/lookup-create-new';
export const VIEW_ALL_RELATED_PATH = 'item/all-related';

/** Complete routes */
export const SETTINGS_GENERAL_PATH = 'settings/general';
export const SETTINGS_PROFILE_PATH = 'settings/user-profile';
export const SETTINGS_CHANGE_PASSWORD_PATH = 'settings/change-password';
export const SETTINGS_NOTIFICATIONS_PATH = 'settings/notifications';
export const SETTINGS_TAG_PATH = 'settings/tag';
export const AUTH_LOGIN_PATH = 'authentication/login';
export const AUTH_CHANGE_PASSW_PATH = 'authentication/change-password';

/** Backend endpoint of the login request (no session token involved) */
export const AUTH_LOGIN_ENDPOINT = '/authenticate/login';

/** Route config paths */
export const HOME_PATH_ID = 'workplace/:id';
export const HOME_PATH_APP_ID = 'workplace/:app/:id';
export const SEARCH_PATH_ID  = 'search-results/:id';
export const HIERARCHY_BROWSER_PATH = 'hierarchy-browser';
export const HIERARCHY_BROWSER_PATH_ID  = 'hierarchy-browser/:id';
export const ITEM_PATH_ID  = 'item/:id';
export const ASSET_PREVIEW_PATH_ID  = 'item/asset_preview/:id';
export const LOOKUP_ADVANCED_SEARCH_PATH_ID  = 'item/lookup-advanced-search/:id';
export const LOOKUP_CREATE_NEW_PATH_ID  = 'item/lookup-create-new/:id';
export const VIEW_ALL_RELATED_PATH_ID  = 'item/all-related/:id';

/**
 * the languages available
 */
export const LANGUAGES_AVAILABLE = ['it-IT', 'en-GB'];

/**
 * Default locale
 */
export const DEFAULT_LOCALE = 'it-IT';

export const UTS = 'uts'; // unicode technical standard
export const LOCALE_DATE_FORMATS = {
  uts: 'yyyy-MM-dd',
  utsTZ: 'yyyy-MM-dd\'T\'HH:mm:ss.SSS\'Z\'',
  'it-IT': 'dd/MM/yyyy',
  'en-GB': 'dd/MM/yyyy',
  'partialM/Y': 'MM/yyyy',
  'partialM-Y': 'MM-yyyy',
  'partialY/M': 'yyyy/MM',
  'partialY-M': 'yyyy-MM',
};

// Page size
export const PAGE_STEP = 25;
// buffer for table scrolling
export const SCROLL_BUFFER = 50;
// value of default value filter for weakReference
export const ZOON_ITEM_REFERENCE_LIMIT_FILTER = 50;
// value of default value filter for autocomplete itmes into component zoon-widget-note
export const ZOON_NOTES_ITEMS_REFERENCE_LIMIT_FILTER = 250;
// snackbar timeout
export const SNACKBAR_TIMEOUT = 7000;
// snackbar class position
export const SNACKBAR_POSITION: SnackbarPositionTypes = 'zoon-position__fixed--left-bottom';

// provides info if a service is mocked ok no
export const MOCK = {
  login: false,            // x tokenF
  logoutNoToken: false,            // x token
  passwRecovery: false,
  confirmPasswRecovery: false,
  passwChange: false,
  logout: false,
  userProfile: false,
  profiles: false,
  traslations: true,
  entities: false,
  widgetsConfig: false,
  items: false,
  itemsCount: false,
  todoList: false,
  othPeopleActivities: false,
  advancedFilter: false,
  notifications: false,
  history: false,
  itemAsset: false,
  itemDetails: false,
  itemTags: false,
  tag: false,
  itemHistory: false,
  getAdvancedSearch: false,
  configUsers: false,
  userLanguages: false,
  userNotifications: false,
  userAvatar: false,
  userPassword: false,
  tokenRefresh: false,
  favorites: false,
  entitiesActions: false,
  itemAction: false,
  workflow: false,
  itemReference: false,
  uploadItemAsset: false,
  itemNotes: false,
  itemsAttachs: false,
  newItemPropConfig: false,
  organizationLogo: false,
  itemAssetVersions: false,
  itemRelated: false,
  itemAssignCollaborator: false,
  allEntities: false,
  allApps: false,
  apps: false,
  lastAppOpen: false,
  notes: false,
  executionRule: false
};

export const APP_PREFIX = 'zoon_';
export const FIELD_AUTOCOMPLETE_SUFFIX = '_autocomplete';
export const RSQL_OPERATORS_RE = /(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g;

export const DEFAULT_ENTITYS_FILTERS: IEntitysFilters = {
  limit: PAGE_STEP.toString(10),
  searchId: null,
  orderBy: 'creationDate',
  type: 'DESC',
  search: []
};

export const DEFAULT_MY_ITEMS_WORKPLACE_FILTERS: IEntitysFilters = {
  limit: PAGE_STEP.toString(10),
  searchId: null,
  orderBy: 'creationDate',
  type: 'DESC',
  search: []
};

export const DEFAULT_WIDGET_HEADER: IEntitysFilters = {
  limit: PAGE_STEP.toString(10),
  searchId: null,
  orderBy: 'creationDate',
  type: 'DESC',
  search: []
};

export const DEFAULT_NOTES_FILTERS = {
  limit: PAGE_STEP.toString(10),
  searchId: null,
  search: []
};

// Config for update Icon actions column
export const ZW_UPDATE_ICON_ACTION_COL_CONFIG = {
  id: null,
  name: 'zoonAssetVersion',
  labelMultilingual: {it: 'Versione', en: 'Version'},
  hidden: '1',
  sortable: null,
  fixedPosition: '',
  visible: '1',
  style: 'zoon-col-xl',
  type: 'zoonAssetVersion',
  order: 1,
  icon: 'update',
  multi: '0'
};

// Config for delete Icon actions column
export const ZW_PREVIEW_ICON_ACTION_COL_CONFIG = {
  id: null,
  name: 'iconAction_preview',
  labelMultilingual: {it: 'Anteprima', en: 'Preview'},
  hidden: '1',
  sortable: null,
  fixedPosition: 'end',
  visible: '1',
  style: 'zoon-col-es',
  type: 'iconAction',
  order: 1,
  icon: 'zoom_in',
  multi: '0'
};


// Config for delete Icon actions column
export const ZW_DELETE_ICON_ACTION_COL_CONFIG = {
  id: null,
  name: 'iconAction_delete',
  labelMultilingual: {it: 'Cancella', en: 'Delete'},
  hidden: '1',
  sortable: null,
  fixedPosition: 'end',
  visible: '1',
  style: 'zoon-col-es',
  type: 'iconAction',
  order: 1,
  icon: 'delete',
  multi: '1'
};

// Config for delete Icon actions column
export const ZW_DOWNLOAD_ICON_ACTION_COL_CONFIG = {
  id: null,
  name: 'iconAction_download',
  labelMultilingual: {it: 'Scarica', en: 'Download'},
  hidden: '1',
  sortable: null,
  fixedPosition: 'end',
  visible: '1',
  style: 'zoon-col-es',
  type: 'iconAction',
  order: 1,
  icon: 'cloud_download',
  multi: '1'
};

/*// Config for view info asset Icon actions column
export const ZW_INFO_ASSET_ICON_ACTION_COL_CONFIG = {
  id: null,
  name: 'iconAction_info_asset',
  labelMultilingual: {it: 'Info', en: 'Info'},
  hidden: '1',
  sortable: null,
  fixedPosition: 'end',
  visible: '1',
  style: 'zoon-col-es',
  type: 'iconAction',
  order: 1,
  icon: 'info'
};*/

export const ZW_CHECKIN_ASSET_COL_CONFIG = {
  id: null,
  name: 'check_in',
  labelMultilingual: {it: '', en: ''},
  hidden: '1',
  sortable: '0',
  fixedPosition: '',
  visible: '1',
  style: '',
  type: 'check_in',
  order: 1,
  icon: '',
  multi: '0'
};

export const ZW_ACTION_ASSET_COL_CONFIG = {
  id: null,
  name: 'multiple_icon_actions',
  labelMultilingual: {it: 'Azioni', en: 'Actions'},
  hidden: '1',
  sortable: '0',
  fixedPosition: 'end',
  visible: '1',
  style: '',
  type: 'multiple_icon_actions',
  order: 1,
  icon: '',
  multi: '0'
};

export const Z_BUTTON_CANCEL = {
  color: '#ffffff',
  class: 'zs-text-color--darkblue zs-border-darkblue',
  icon: 'undo',
  labelMultilingual: {en: 'Cancel', it: 'Annulla'},
  name: 'cancel',
  required: [],
  system: undefined,
  hidden: true
};

export const Z_BUTTON_RESET_ITEM = {
  color: '#ffffff',
  class: 'zs-text-color--darkblue  zs-bg-seashell',
  icon: 'refresh',
  labelMultilingual: {en: 'Reset', it: 'Ripristina'},
  name: 'reset',
  required: [],
  system: undefined,
  disabled: true,
  hidden: true
};

// Config for preview asset delete action
export const ZW_PREVIEW_ASSET_DELETE_ACTION_CONFIG = {
  id: null,
  name: 'action_delete',
  labelMultilingual: {it: 'Rimuovi versione', en: 'Remove version'}
};

// Config for preview asset download action
export const ZW_PREVIEW_ASSET_DOWNLOAD_ACTION_CONFIG = {
  id: null,
  name: 'action_download',
  labelMultilingual: {it: 'Download', en: 'Download'}
};

// Config for preview asset update action
export const ZW_PREVIEW_ASSET_RESTORE_ACTION_CONFIG = {
  id: null,
  name: 'iconAction_restore',
  labelMultilingual: {it: 'Ripristina questa versione', en: 'Restore this version'}
};

// const for update version from Asset preview
export const Z_RESTORE_ASSET_DIALOG_CONFIG = {
  panelClass: 'zoon-widget-restore-asset-dialog__container',
  id: 'zw-restore-asset',
  ariaLabel: 'RestoreAsset',
  disableClose: true,
  autoFocus: true,
  data: null
};

// const form message dialog restore version
export const MESSAGE_RESTORE_DIALOG = {
  it: 'Verrà ripristinata la versione denominata \'VERSIONE {number-version}\' dell\'asset attuale. Scegli con quale versione vuoi ripristinare:',
  en: 'The version named \'VERSION {number-version}\' of the current asset will be restored. Choose which version you want to restore with:'
}

// const for value minor
export const MINOR = 'minor';

// const for value major
export const MAJOR = 'major';
