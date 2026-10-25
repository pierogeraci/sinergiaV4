export type BpmnVersionStatus = 'DRAFT' | 'PUBLISHING' | 'PUBLISHED' | 'FAILED';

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
}

export interface IBpmnDraftRequest {
  processKey?: string;
  name?: string;
  bpmn: string;
  svg?: string | null;
  revision?: number;
}
