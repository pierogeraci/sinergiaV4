// snackbar class position
import {IMenu, ISearchCriteria, SearchSortDirection, SnackbarPositionTypes} from './general-interface';

/** Partial routes */
export const ROOT_PATH = '';
// client manage module path
export const CLIENT_PATH = 'client';
// home path
export const HOME_PATH = 'home';
// apps list path
export const APPS_LIST_PATH = 'apps';
// entity manage module path
export const ENTITY_MANAGE = 'entity-manage';
// entity form
export const ENTITY_FORM_PATH = 'entity';
export const ENTITY_ID_FORM_PATH = ENTITY_FORM_PATH + '/:id';
// entity list
export const ENTITY_LIST_PATH = 'entities';
//simple property form
export const SIMPLE_PROPERTY_FORM_PATH = ':entityId/simple-property';
export const SIMPLE_PROPERTY_ID_FORM_PATH = SIMPLE_PROPERTY_FORM_PATH + '/:id';
export const SYSTEM_SIMPLE_PROPERTY_ID_FORM_PATH = ':entityId/system-simple-property'+ '/:id';
//simple property of sctrucured (sub-propertyy) form
export const SUB_SIMPLE_PROPERTY_FORM_PATH = ':entityId/:structuredId/simple-property';
export const SUB_SIMPLE_PROPERTY_ID_FORM_PATH = SUB_SIMPLE_PROPERTY_FORM_PATH + '/:id'; // todo verificare se serve
//structured property form
export const STRUCTURED_PROPERTY_FORM_PATH = ':entityId/structured-property';
export const STRUCTURED_PROPERTY_ID_FORM_PATH = STRUCTURED_PROPERTY_FORM_PATH + '/:id';
export const SYSTEM_STRUCTURED_PROPERTY_ID_FORM_PATH = ':entityId/system-structured-property'+ '/:id';
// job form
export const JOB_FORM_PATH = ':entityId/job';
export const JOB_ID_FORM_PATH = JOB_FORM_PATH + '/:id';
export const SYSTEM_JOB_FORM_ID_FORM_PATH = ':entityId/system-job' + '/:id';
//actions
export const ACTION_FORM_PATH = ':entityId/action';
export const ACTION_FORM_ID_FORM_PATH = ACTION_FORM_PATH + '/:id';
export const SYSTEM_ACTION_FORM_ID_FORM_PATH = ':entityId/system-action' + '/:id';
//layout
export const LAYOUT_FORM_PATH = ':entityId/layout';
export const LAYOUT_FORM_ID_FORM_PATH = LAYOUT_FORM_PATH + '/:id';
// content
export const CONTENT_FORM_PATH = ':entityId/content';
export const CONTENT_ID_FORM_PATH = CONTENT_FORM_PATH + '/:id';
export const SYSTEM_CONTENT_ID_FORM_PATH = ':entityId/system-content' + '/:id';
//permissions path
export const PERMISSION_FORM_PATH = ':entityId/permission';
export const PERMISSION_ID_FORM_PATH = PERMISSION_FORM_PATH + '/:id';
export const SYSTEM_PERMISSION_ID_FORM_PATH = ':entityId/system-permission' + '/:id';
//Workflow
export const WORKFLOW_FORM_PATH = ':entityId/workflow';
export const WORKFLOW_ID_FORM_PATH = WORKFLOW_FORM_PATH + '/:id';
export const SYSTEM_WORKFLOW_ID_FORM_PATH = ':entityId/system-workflow' + '/:id';
//policy path
export const POLICY_FORM_PATH = ':entityId/policy';
export const POLICY_ID_FORM_PATH = POLICY_FORM_PATH + '/:id';
export const SYSTEM_POLICY_ID_FORM_PATH = ':entityId/system-policy' + '/:id';
// organizaztion chart module path
export const ORGANIZATION_CHART = 'organization-chart';
// BPMN editor route
export const BPMN_PROCESS_PATH = 'bpmn-processes';
// group form path
export const GROUP_FORM_PATH = 'group';
export const GROUP_ID_FORM_PATH = GROUP_FORM_PATH + '/:id';
// role form path
export const ROLE_FORM_PATH = ':groupId/role';
export const ROLE_ID_FORM_PATH = ROLE_FORM_PATH + '/:id';
// profile form path
export const PROFILE_FORM_PATH = ':groupId/:roleId/profile';
export const PROFILE_ID_FORM_PATH = ':groupId/:roleId/profile/:id';
// user form path
export const USER_FORM_PATH = 'user';
export const USER_ID_FORM_PATH = USER_FORM_PATH + '/:id';
// users list path
export const USER_LIST_PATH = 'users';
// application role form path
export const APPLICATION_ROLE_FORM_PATH = 'application-role';
export const APPLICATION_ROLE_ID_FORM_PATH = APPLICATION_ROLE_FORM_PATH + '/:id';
export const APPLICATION_ROLE_LIST_PATH = 'application-role-list';
// rule form path
export const RULE_FORM_PATH = 'rule';
export const RULE_ID_FORM_PATH = RULE_FORM_PATH + '/:id';
// rules list path
export const RULES_LIST_PATH = 'rules';
// integration keys (sinergia-api)
export const INTEGRATION_KEYS_LIST_PATH = 'integration-keys';
export const INTEGRATION_KEY_FORM_PATH = 'integration-key';
export const INTEGRATION_KEY_ID_FORM_PATH = INTEGRATION_KEY_FORM_PATH + '/:id';
/**
 * the languages available
 */
export const LANGUAGES_AVAILABLE = ['it-IT', 'en-GB'];
/**
 * Default locale
 */
export const DEFAULT_LOCALE = 'it-IT';
/**
 * Default locale
 */
export const DEFAULT_LANGUAGE = 'it';

export const SNACKBAR_TIMEOUT = 7000;

export const SNACKBAR_POSITION: SnackbarPositionTypes = 'sinergia-position__fixed--left-bottom';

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

// configuration for confirm dialog
export const Z_CONFIRM_DIALOG_CONFIG = {
  panelClass: 'sinergia-widget-confirm-dialog__container',
  id: 'zw-confirm',
  ariaLabel: 'ConfirmDialog',
  disableClose: true,
  autoFocus: false,
  data: {
    title: null,
    message: null,
    labelButtonConfim: null,
    styleButtonConfim: ''
  }
};

// configuration for confirm dialog
export const Z_TYPE_PROPERTY_CONFIG = {
  width: '400px',
  id: 'zw-type-property',
  ariaLabel: 'TypePropertyDialog',
  disableClose: false,
  autoFocus: false,
};

// configuration for profile dialog
export const ZW_NEW_ACCORDION_DIALOG_CONFIG = {
  id: 'zw-new-accordion',
  panelClass: 'sinergia-widget-new-accordion__container',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  hasBackdrop: false,
  ariaLabel: 'accordion',
  disableClose: false,
  autoFocus: false
};

/** Main Manu **/
export const MAIN_MENU: IMenu[] = [
  {
    "id": 1,
    "icon": "pie_chart_outline",
    "externalPath": "0",
    "path": "client/home",
    "order": 1,
    "key": "home",
    "style": null,
    "label": "header.homepage",
    "children": []
  },
  {
    "id": 3,
    "icon": "rule",
    "externalPath": "0",
    "path": "/client/rules",
    "order": 3,
    "key": "rules",
    "style": null,
    "label": "header.rule",
    "children": []
  },
  {
    "id": 2,
    "icon": "view_agenda",
    "externalPath": "0",
    "path": "entity-manage/entities",
    "order": 2,
    "key": "entity",
    "style": null,
    "label": "header.entity",
    "children": []
  },
  {
    "id": 4,
    "icon": "schema",
    "path": 'organization-chart/home',
    "order": 4,
    "key": "organization-chart",
    "style": null,
    "externalPath": "0",
    "label": "header.organization-chart",
    "children": []
  },
  {
    "id": 5,
    "icon": 'admin_panel_settings',
    "externalPath": "0",
    "path": "/organization-chart/application-role-list",
    "order": 5,
    "key": "roleDefinitionList",
    "style": null,
    "label": "header.application-role",
    "children": []
  },
  {
    "id": 7,
    "icon": 'people',
    "externalPath": "0",
    "path": "/organization-chart/users",
    "order": 7,
    "key": "userManagement",
    "style": null,
    "label": "header.user",
    "children": []
  },
  {
    "id": 8,
    "icon": "account_tree",
    "externalPath": "0",
    "path": `/${BPMN_PROCESS_PATH}`,
    "order": 8,
    "key": "bpmn-processes",
    "style": null,
    "label": "header.bpmn-processes",
    "children": []
  },
  {
    "id": 9,
    "icon": "vpn_key",
    "externalPath": "0",
    "path": "/client/integration-keys",
    "order": 9,
    "key": "integration-keys",
    "style": null,
    "label": "header.integration-keys",
    "children": []
  }
  // ,{
  //   "id": 11,
  //   "icon": "domain_verification",
  //   "externalPath": "0",
  //   "path": "/client/apps",
  //   "order": 11,
  //   "key": "apps",
  //   "style": null,
  //   "labelMultilingual": {
  //     "it": "Applicazioni",
  //     "en": "Applications"
  //   },
  //   "children": []
  // }
];


/** Default pagination **/
// Page size
export const PAGE_STEP = 25;
// buffer for table scrolling
export const SCROLL_BUFFER = 50;

// default filter for paginated list
export const DEFAULT_FILTER_PAGINATION: ISearchCriteria = {
  pageSize: PAGE_STEP,
  pageNumber: 0,
  sortOrder: {
    fieldName: '',
    direction: SearchSortDirection.desc
  },
  filters: []
};

export const BOOLEAN_FILTER_COMBOBOX = [
  {
    key: 'true',
    label: 'table.filters.true'
  },
  {
    key: 'false',
    label: 'table.filters.false'
  }
];

// configuration for new custom filter form
export const NEW_CUSTOM_FILTER_FIELDS = [
  {
    type: 'combobox',
    name: 'propertyName',
    labelMultilingual: {it: 'Colonna', en: 'Column'},
    validator: 'required',
  },
  {
    type: 'combobox',
    name: 'operators',
    labelMultilingual: {it: 'Operatore', en: 'Operator'},
    validator: 'required'
  },
  {
    type: '',
    name: 'value',
    labelMultilingual: {it: 'Valore', en: 'Value'},
    validator: 'required'
  }
];
