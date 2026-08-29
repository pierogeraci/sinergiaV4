import {baseZoonDocument, IMultilingual} from '../../shared/models/general-interface';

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
  icon?: string;
  iconColor?: string;
  children: any[] | null;
}

/**
 * Rule interface
 */
export interface IRule extends baseZoonDocument {
  id?: string;
  name: string;
  description?: string;
  code: string;
  language: string;
  usage: string;
}

/**
 * Response structure when requesting rule configuration details.
 */
export interface IRuleConfigurationResponse {
  language: string;
  ruleType: string;
  ruleCode: string;
}

