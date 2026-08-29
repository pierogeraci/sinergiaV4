// App list view settings
import {ISecondLineHeader, TableConfig} from '../../shared/models/general-interface';

/**
 * Second line header fo  client module
 */

// Const for display second line header for Applications page
export const SECOND_LINE_HEADER_APPLICATIONS: ISecondLineHeader = {
  label: 'header.second-line.apps',
  icon: 'event_available',
  type: 'info'
};


// Const for display second line header for App builder
export const SECOND_LINE_HEADER_APP_BUILDER: ISecondLineHeader = {
  label: 'header.second-line.new-application',
  icon: 'arrow_back',
  type: 'immersive'
};

// Const for display second line header for Rules page
export const SECOND_LINE_HEADER_RULES_MANAGEMENT: ISecondLineHeader = {
  label: 'header.second-line.rule-manage',
  icon: 'rule',
  type: 'info'
};

// Simple table config for rules (adjust as needed)
export const RULE_TABLE_CONFIG: TableConfig  = {
  name: {
    type: 'link',
    label: 'table.rules.name',
    sortable: true,
    style: '',
    formType: 'string'
  },
  description: {
    type: 'string',
    label: 'table.rules.description',
    sortable: false,
    style: '',
    formType: 'string'
  },
  usage: {
    type: 'string',
    label: 'table.rules.usage',
    sortable: true,
    style: '',
    formType: 'string'
  },
  language: {
    type: 'string',
    label: 'table.rules.language',
    sortable: true,
    style: '',
    formType: 'string'
  }
};

export const VALIDATION_RULE = 'validation'
export const TITLE_RULE = 'title'
export const CREATION_RULE = 'creation'
export const VALUES_RULE = 'values'
export const ACTION_RULE = 'action'
export const PRINCIPAL_RULE = 'principal'
export const ENTITY_ACTION_RULE = 'entityaction'
