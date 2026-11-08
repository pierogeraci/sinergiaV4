import {ISecondLineHeader, TableConfig} from '../../shared/models/general-interface';
import {ENTITY_TYPE_CHILDREN_TREE} from '../../entity-manage/models/settings';

/**
 * const for display second line header for organization dashboard page
 */
export const SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT: ISecondLineHeader = {
  label: 'header.second-line.organization-chart',
  icon: 'schema',
  type: 'info'
};

// user list config
export const USER_TABLE_CONFIG: TableConfig  = {
  username: {
    type: 'link',
    label: 'table.users.username',
    sortable: true,
    style: '',
    formType: 'string'
  },
  firstName: {
    type: 'string',
    label: 'table.users.firstName',
    sortable: true,
    style: '',
    formType: 'string'
  },
  lastName: {
    type: 'string',
    label: 'table.users.lastName',
    sortable: true,
    style: '',
    formType: 'string'
  },
  email: {
    type: 'string',
    label: 'table.users.email',
    sortable: true,
    style: '',
    formType: 'string'
  },
  enabled: {
    type: 'boolean',
    label: 'table.users.enabled',
    sortable: false,
    style: '',
    formType: 'boolean'
  },
  searchable: {
    type: 'boolean',
    label: 'table.users.searchable',
    sortable: false,
    style: '',
    formType: 'boolean'
  },
  defaultProfile: {
    type: 'string',
    label: 'table.users.defaultProfile',
    sortable: true,
    style: '',
    formType: 'string'
  }
};

/** Organization chart action */
// action for new role
export const NEW_ROLE_ACTION = {
  key: 'new-role',
  label: 'header.group-menu.new-role'
};
// action for new role
export const NEW_PROFILE_ACTION = {
  key: 'new-profile',
  label: 'header.group-menu.new-profile'
};

// application role list config
export const APPLICATION_ROLE_TABLE_CONFIG: TableConfig  = {
  roleName: {
    type: 'link',
    label: 'table.application-role.roleName',
    sortable: true,
    style: '',
    formType: 'string'
  },
  description: {
    type: 'string',
    label: 'table.application-role.description',
    sortable: true,
    style: '',
    formType: 'string'
  }
};

/**
 * const for organization-chart of children tree (1° level)
 */
export const ORGANIZATION_CHART_TYPE_CHILDREN_TREE = {
  group: 'group',
  role: 'role',
  profile: 'profile'
}

// Menu voice's entityType / icon const
export const ORGANIZATION_CHART_TYPE_VOICE_MENU_ICON = [
  {
    type: ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group,
    icon: 'meeting_room'
  },
  {
    type: ORGANIZATION_CHART_TYPE_CHILDREN_TREE.role,
    icon: 'business_center'
  },
  {
    type: ORGANIZATION_CHART_TYPE_CHILDREN_TREE.profile,
    icon: 'person'
  }
];

export const ROLE_CHILDREN_ORGANIZATION_CHART_MENU = {
  id: null,
  name: 'header.group-menu.role',
  type: 'role',
  parentId: null,
  icon: 'business_center',
  actions: {
    matMenuActions: []
  },
  children: []
}

export const DEFAULT_BASE_ID_ROLE_ORGANIZATION_CHART_MENU = 'roles_'

// configuration for confirm dialog
export const Z_RESET_PASSWORD_DIALOG_CONFIG = {
  panelClass: 'sinergia-widget-reset-password__container',
  id: 'zw-reset-passw',
  ariaLabel: 'ResetPassword',
  disableClose: true,
  autoFocus: false,
  data: {
    title: null,
    message: null,
    labelButtonConfim: null,
    styleButtonConfim: ''
  }
};
