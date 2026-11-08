import {ISecondLineHeader, TableConfig} from '../../shared/models/general-interface';

/**
 * const for entityType of children tree (1° level)
 */
export const ENTITY_TYPE_CHILDREN_TREE = {
  entity: 'entity',
  property: 'property',
  propertySimple: 'simple-property',
  propertyStructured: 'structured-property',
  contained: 'contained',
  permission: 'permission',
  action: 'action',
  job: 'job',
  policy: 'policy',
  workflow: 'workflow',
  layout: 'layout'
}

// Menu voice's entityType / icon const
export const ENTITY_TYPE_VOICE_MENU_ICON = [
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.entity,
    icon: 'space_dashboard'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.property,
    icon: 'spa'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.propertySimple,
    icon: 'eco'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.propertyStructured,
    icon: 'grass'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.contained,
    icon: 'inbox'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.permission,
    icon: 'lock_open'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.action,
    icon: 'fact_check'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.job,
    icon: 'build'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.policy,
    icon: 'offline_pin'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.workflow,
    icon: 'mediation'
  },
  {
    entityType: ENTITY_TYPE_CHILDREN_TREE.layout,
    icon: 'dashboard'
  }
];

//Const for entities menu
export const FIRST_LEVEL_TREE_ENTITIES_MENU = [
  {
    children: null,
    name: 'header.entity-menu.' + ENTITY_TYPE_CHILDREN_TREE.property,
    entityType: ENTITY_TYPE_CHILDREN_TREE.property,
    id: ENTITY_TYPE_CHILDREN_TREE.property,
    hasChildToWsRest: true,
    parentNode: null,
    path: 'entity-manage/:entityId/{type}',
    systemEntity: false
  },
  {
    children: null,
    name: 'header.entity-menu.' + ENTITY_TYPE_CHILDREN_TREE.contained,
    entityType: ENTITY_TYPE_CHILDREN_TREE.contained,
    id: ENTITY_TYPE_CHILDREN_TREE.contained,
    hasChildToWsRest: true,
    parentNode: null,
    path: 'entity-manage/:entityId/content',
    systemEntity: false
  },
  {
    children: null,
    name: 'header.entity-menu.' + ENTITY_TYPE_CHILDREN_TREE.permission,
    entityType: ENTITY_TYPE_CHILDREN_TREE.permission,
    id: ENTITY_TYPE_CHILDREN_TREE.permission,
    hasChildToWsRest: true,
    parentNode: null,
    path: 'entity-manage/:entityId/permission',
    systemEntity: false
  },
  {
    children: null,
    name: 'header.entity-menu.' + ENTITY_TYPE_CHILDREN_TREE.action,
    entityType: ENTITY_TYPE_CHILDREN_TREE.action,
    id: ENTITY_TYPE_CHILDREN_TREE.action,
    hasChildToWsRest: true,
    parentNode: null,
    path: 'entity-manage/:entityId/action',
    systemEntity: false
  },
  {
    children: null,
    name: 'header.entity-menu.' + ENTITY_TYPE_CHILDREN_TREE.job,
    entityType: ENTITY_TYPE_CHILDREN_TREE.job,
    id: ENTITY_TYPE_CHILDREN_TREE.job,
    hasChildToWsRest: true,
    parentNode: null,
    path: 'entity-manage/:entityId/job',
    systemEntity: false
  },
  {
    children: null,
    name: 'header.entity-menu.' + ENTITY_TYPE_CHILDREN_TREE.policy,
    entityType: ENTITY_TYPE_CHILDREN_TREE.policy,
    id: ENTITY_TYPE_CHILDREN_TREE.policy,
    hasChildToWsRest: true,
    parentNode: null,
    path: 'entity-manage/:entityId/policy',
    systemEntity: false
  },
  {
    children: null,
    name: 'header.entity-menu.' + ENTITY_TYPE_CHILDREN_TREE.workflow,
    entityType: ENTITY_TYPE_CHILDREN_TREE.workflow,
    id: ENTITY_TYPE_CHILDREN_TREE.workflow,
    hasChildToWsRest: true,
    parentNode: null,
    path: 'entity-manage/:entityId/workflow',
    systemEntity: false
  },
  {
    children: null,
    name: 'header.entity-menu.' + ENTITY_TYPE_CHILDREN_TREE.layout,
    entityType: ENTITY_TYPE_CHILDREN_TREE.layout,
    id: ENTITY_TYPE_CHILDREN_TREE.layout,
    hasChildToWsRest: true,
    parentNode: null,
    path: 'entity-manage/:entityId/layout',
    systemEntity: false
  }
];

// configuration for info entity icon dialog
export const ZW_INFO_ICON_DIALOG_CONFIG = {
  id: 'zw-info-icon',
  panelClass: 'sinergia-widget-icon-info__container',
  backdropClass: 'cdk-overlay-transparent-backdrop',
  hasBackdrop: true,
  ariaLabel: 'IconEntity',
  disableClose: false,
  autoFocus: false,
  position: null
};

export const ENTITY_TABLE_CONFIG: TableConfig = {
  entityName: {label: 'table.entities.entityName', type: 'link', sortable: true, formType: 'string'},
  labelSingleIT: {label: 'table.entities.labelSingleIT', type: 'text', sortable: true, formType: 'string'},
  labelSingleEN: {label: 'table.entities.labelSingleEN', type: 'text', sortable: true, formType: 'string'},
  labelMultiIT: {label: 'table.entities.labelMultiIT', type: 'text', sortable: true, formType: 'string'},
  labelMultiEN: {label: 'table.entities.labelMultiEN', type: 'text', sortable: true, formType: 'string'}
}

// Const for display second line header for entity manage page
export const SECOND_LINE_HEADER_ENTITIES: ISecondLineHeader = {
  label: 'header.second-line.entities',
  icon: 'view_agenda',
  type: 'info'
};

// action type
export const ACTION_SAVE = 'Salva';
export const ACTION_DELETE = 'Elimina';
export const ACTION_CUSTOM = 'Custom';

// default status for draft (not versionable) entity
export const DRAFT_ENTITY_STATUS = 0;
// default status for publish (versionable) entity
export const PUBLISH_ENTITY_STATUS = 1;

export const SYSTEM_ACTION = 'system-action';
export const SYSTEM_JOB = 'system-job';
export const SYSTEM_SIMPLE_PROPERTY = 'system-simple-property';
export const SYSTEM_STRUCTURED_PROPERTY = 'system-structured-property';
export const SYSTEM_CONTENT = 'system-content';
export const SYSTEM_WORKFLOW = 'system-workflow';
export const SYSTEM_PERMISSION = 'system-permission';
export const SYSTEM_POLICY = 'system-policy';

// const for principalType 'Chinque' for policy ace
export const PRINCIPAL_TYPE_CHIUNQUE = 'Chiunque'

export const SIMPLE_PROPERTY_TYPE = 'simple-property';
export const STRUCTURED_PROPERTY_TYPE = 'structured-property';


