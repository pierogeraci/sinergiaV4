import {baseSinergiaDocument, IMultilingual} from '../../shared/models/general-interface';

/**
 * Interface of entities menu
 */
export interface IEntityMenuVoice {
  id: string;
  entityName: string;
  labelSingleEN: string;
  labelSingleIT: string;
  name: string;
  entityType: string;
  parentNode?: string | null;
  state: string;
  syncStatus?: 'UNKNOWN' | 'PENDING' | 'PROCESSED' | 'ERROR';
  icon?: string;
  iconColor?: string;
  children: any[] | null;
}

/**
 * Rule interface
 */
export interface IRule extends baseSinergiaDocument {
  id?: string;
  name: string;
  description?: string;
  code: string;
  language: string;
  usage: string;
}

/**
 * Request used to execute the rule currently open in the editor without saving it.
 */
export interface IRuleTestRequest {
  name: string;
  code: string;
  parameters: { [key: string]: unknown };
}

/**
 * Response returned by the Janino test endpoint.
 */
export interface IRuleTestResponse {
  success: boolean;
  result: unknown;
  errorType?: 'COMPILATION_ERROR' | 'RUNTIME_ERROR';
  message?: string;
}

/**
 * Data passed from the rule form to the test dialog.
 */
export interface IRuleTestDialogData {
  name: string;
  code: string;
}

/**
 * Response structure when requesting rule configuration details.
 */
export interface IRuleConfigurationResponse {
  language: string;
  ruleType: string;
  ruleCode: string;
}

