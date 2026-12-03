import {resolveSnackbarMessage} from './snackbar-message';

describe('resolveSnackbarMessage', () => {
  it('keeps plain codes and texts unchanged', () => {
    expect(resolveSnackbarMessage('ENTITY_UPDATED')).toEqual({message: 'ENTITY_UPDATED', text: 'ENTITY_UPDATED'});
  });

  it('uses the code of an object body and keeps its message as fallback text', () => {
    expect(resolveSnackbarMessage({code: 'WORKFLOW_DEDICATED_ENDPOINT_REQUIRED', message: 'Modificare i workflow'}))
      .toEqual({message: 'WORKFLOW_DEDICATED_ENDPOINT_REQUIRED', text: 'Modificare i workflow'});
  });

  it('prefers errorCode and reads JSON nested as a string in message', () => {
    const nested = JSON.stringify({errorCode: 'ENTITY_INHERITANCE_CONFLICT', message: 'Conflitto'});
    expect(resolveSnackbarMessage({status: 409, message: nested}))
      .toEqual({message: 'ENTITY_INHERITANCE_CONFLICT', text: 'Conflitto'});
  });

  it('shows the readable message of a body without code', () => {
    expect(resolveSnackbarMessage({status: 500, error: 'Internal Server Error', message: 'Dettaglio'}))
      .toEqual({message: 'Dettaglio', text: 'Dettaglio'});
  });

  it('falls back to the generic error when nothing is readable', () => {
    expect(resolveSnackbarMessage(null)).toEqual({message: 'INTERNAL_SERVER_ERROR'});
    expect(resolveSnackbarMessage({})).toEqual({message: 'INTERNAL_SERVER_ERROR'});
  });

  it('never produces [object Object]', () => {
    expect(resolveSnackbarMessage({error: {foo: 'bar'}}).message).not.toContain('[object');
  });
});
