import {entityBaseId, inheritanceConflictMessage} from './entity-base-selection';
import {IEntity} from './interfaces';

describe('Existing entity base selection', () => {
  it('retains the base ID before any selection and after selecting an option', () => {
    expect(entityBaseId('base-a')).toBe('base-a');
    expect(entityBaseId({id: 'base-b'} as IEntity)).toBe('base-b');
    expect(entityBaseId(null)).toBeNull();
    expect(entityBaseId(undefined)).toBeNull();
  });
  it('shows the field conflict through string-wrapped service responses', () => {
    const message = "Conflitto nell'eredità del campo 'pec': identificativo differente.";
    const error = {error: {message: JSON.stringify({errorCode: 'ENTITY_INHERITANCE_CONFLICT', message})}};
    expect(inheritanceConflictMessage(error)).toBe(message);
    expect(inheritanceConflictMessage({error: 'OTHER_ERROR'})).toBeNull();
  });
});
