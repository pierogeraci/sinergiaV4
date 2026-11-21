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


/**
 * Integration key as returned by the engine: never contains the secret or its digest.
 */
export interface IIntegrationKey {
  id: string;
  keyId: string;
  name: string;
  userId: string;
  username: string;
  profileId: string;
  profileName: string;
  rules: string[];
  permissions: string[];
  enabled: boolean;
  revoked: boolean;
  expired: boolean;
  imported: boolean;
  expiresAt: string;
  creationDate: string;
  creationUser: string;
  modificationDate: string;
  modificationUser: string;
  rotatedAt?: string;
  rotatedBy?: string;
  revokedAt?: string;
  revokedBy?: string;
}

/** Data accepted when issuing or updating a key (user and profile count only at issuance). */
export interface IIntegrationKeyRequest {
  name: string;
  userId?: string;
  profileId?: string;
  rules: string[];
  expiresAt: string;
}

/** Key just issued or rotated: {@link key} is shown once and is not retrievable afterwards. */
export interface IIssuedIntegrationKey {
  view: IIntegrationKey;
  key: string;
}

/** API rule that can be granted to a key. */
export interface IGrantableRule {
  name: string;
  description: string;
}
