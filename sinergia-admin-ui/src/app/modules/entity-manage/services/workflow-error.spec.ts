import {workflowError} from './workflow-error';

describe('Workflow protection notice translation keys', () => {
  it('selects the explanation for blocked deletion and replacement', () => {
    expect(workflowError({status: 409, error: {code: 'WORKFLOW_IN_USE', message: 'Pratiche aperte'}}))
      .toBe('WORKFLOW_IN_USE');
  });

  it('selects the retry explanation when the usage check fails', () => {
    expect(workflowError({status: 503, error: {code: 'WORKFLOW_USAGE_UNAVAILABLE'}}))
      .toBe('WORKFLOW_USAGE_UNAVAILABLE');
  });

  it('preserves plain-text errors and handles empty or unexpected bodies', () => {
    expect(workflowError({error: 'INTERNAL_SERVER_ERROR'})).toBe('INTERNAL_SERVER_ERROR');
    expect(workflowError({error: {}})).toBe('INTERNAL_SERVER_ERROR');
    expect(workflowError(undefined)).toBe('INTERNAL_SERVER_ERROR');
  });
});
