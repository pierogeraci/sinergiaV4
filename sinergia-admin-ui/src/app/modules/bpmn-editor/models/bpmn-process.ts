export type BpmnVersionStatus = 'DRAFT' | 'PUBLISHING' | 'PUBLISHED' | 'FAILED' | 'UNPUBLISHED';

export interface IBpmnIssue {
  code: string;
  elementId?: string | null;
  params?: Record<string, string>;
  severity?: 'ERROR' | 'WARNING';
}

export interface IBpmnProcessSummary {
  processKey: string;
  name: string;
  draftId: string | null;
  draftRevision: number | null;
  latestVersion: number | null;
  latestVersionStatus: BpmnVersionStatus | null;
  latestPublishedVersion: number | null;
  latestPublishedContainerId: string | null;
  /** Versioni attualmente pubblicate, dalla più recente (ritirate e fallite escluse). */
  publishedVersions?: number[] | null;
}

export interface IBpmnProcessVersion {
  id: string;
  processKey: string;
  name: string;
  status: BpmnVersionStatus;
  version: number | null;
  revision: number;
  bpmn?: string | null;
  svg?: string | null;
  validationIssues?: IBpmnIssue[] | null;
  containerId?: string | null;
  failureCode?: string | null;
  failureDetail?: string | null;
  publishedDate?: string | null;
  unpublishedDate?: string | null;
  unpublishedUser?: string | null;
}

/** Workflow di un'entità corrente che usa il container di una versione pubblicata. */
export interface IBpmnEntityWorkflowReference {
  entityId: string;
  entityName: string;
  entityLabel?: string | null;
  workflowName: string;
}

/** Chi usa una versione pubblicata: se qualcosa la usa non può essere ritirata. */
export interface IBpmnProcessUsage {
  containerId: string;
  containerPresent: boolean;
  activeInstances: number;
  entityWorkflows: IBpmnEntityWorkflowReference[];
}

export interface IBpmnPackageProcess {
  fileName: string;
  processId: string;
  name: string;
}

export interface IBpmnPackageContent extends IBpmnPackageProcess {
  bpmn: string;
}

export interface IBpmnDraftRequest {
  processKey?: string;
  name?: string;
  bpmn: string;
  svg?: string | null;
  revision?: number;
}

/** Esito della ripubblicazione: changed = false se la versione era già pubblicata con container attivo. */
export interface IBpmnRepublication {
  version: IBpmnProcessVersion;
  changed: boolean;
}
