import {of, throwError} from 'rxjs';
import {IEntity, IProperty} from '../models/interfaces';
import {EntityOpenPropertySelection, EntityOpenPropertyStore} from '../models/entity-open-property-selection';

describe('Entity open field selection', () => {
  let http: jasmine.SpyObj<EntityOpenPropertyStore>;
  let service: EntityOpenPropertySelection;
  let property: IProperty;
  let entity: IEntity;

  beforeEach(() => {
    http = jasmine.createSpyObj('HttpEntityService', ['getEntity', 'saveChangesEntity']);
    service = new EntityOpenPropertySelection(http);
    property = {id: 'p1', entityId: 'entity-after-property-save', propertyName: 'subject',
      tableColumn: true, type: 'string'} as IProperty;
    entity = {id: property.entityId, properties: [property], openPropertyName: 'code',
      defaultLayoutId: 'layout1', showAuditColumns: true, permissions: [{id: 'permission1'}]} as IEntity;
    http.getEntity.and.returnValue(of(entity));
    http.saveChangesEntity.and.callFake((_id, payload) =>
      of({...payload, id: 'entity-after-selection-save'}));
  });

  it('selects the field on the current entity and preserves the full configuration', () => {
    service.saveSelection(property, 'subject', true).subscribe(result => {
      expect(result.entityId).toBe('entity-after-selection-save');
      expect(result.id).toBe('p1');
    });
    expect(http.getEntity).toHaveBeenCalledOnceWith('entity-after-property-save');
    expect(http.saveChangesEntity).toHaveBeenCalledOnceWith(entity.id, {...entity, openPropertyName: 'subject'});
    expect(entity.openPropertyName).toBe('code');
  });

  it('does not rewrite the entity when the field is already selected', () => {
    entity.openPropertyName = 'subject';
    service.saveSelection(property, 'subject', true).subscribe();
    expect(http.saveChangesEntity).not.toHaveBeenCalled();
  });

  it('clears the selected field explicitly', () => {
    entity.openPropertyName = 'subject';
    service.saveSelection(property, 'subject', false).subscribe();
    expect(http.saveChangesEntity).toHaveBeenCalledWith(entity.id, {...entity, openPropertyName: ''});
  });

  it('does not clear a different field when saving an unchecked property', () => {
    service.saveSelection(property, 'subject', false).subscribe();
    expect(http.saveChangesEntity).not.toHaveBeenCalled();
  });

  it('carries the selection to the new technical name on rename', () => {
    entity.openPropertyName = 'oldSubject';
    service.saveSelection(property, 'oldSubject', true).subscribe();
    expect(http.saveChangesEntity.calls.mostRecent().args[1].openPropertyName).toBe('subject');
  });

  it('clears the original selected name even when the property was renamed', () => {
    entity.openPropertyName = 'oldSubject';
    service.saveSelection(property, 'oldSubject', false).subscribe();
    expect(http.saveChangesEntity.calls.mostRecent().args[1].openPropertyName).toBe('');
  });

  it('clears the choice when the server already carried it to the new name', () => {
    entity.openPropertyName = 'subject';
    service.saveSelection(property, 'oldSubject', false).subscribe();
    expect(http.saveChangesEntity.calls.mostRecent().args[1].openPropertyName).toBe('');
  });

  it('clears the selection before the property save and returns the current identifiers', () => {
    entity.openPropertyName = 'subject';
    http.saveChangesEntity.and.returnValue(of({...entity, id: 'entity-v2', openPropertyName: null,
      properties: [{...property, id: 'p1-v2'}]}));
    let ids: {entityId: string, propertyId: string} | undefined;
    service.clearBeforePropertySave('entity-after-property-save', 'subject').subscribe(result => ids = result);
    expect(http.saveChangesEntity).toHaveBeenCalledOnceWith(entity.id, {...entity, openPropertyName: ''});
    expect(ids).toEqual({entityId: 'entity-v2', propertyId: 'p1-v2'});
  });

  it('does not rewrite the entity if another field is selected before the property save', () => {
    let ids: {entityId: string, propertyId: string} | undefined;
    service.clearBeforePropertySave(entity.id, 'subject').subscribe(result => ids = result);
    expect(http.saveChangesEntity).not.toHaveBeenCalled();
    expect(ids).toEqual({entityId: entity.id, propertyId: 'p1'});
  });

  it('surfaces entity save errors instead of reporting a successful selection', () => {
    http.saveChangesEntity.and.returnValue(throwError(() => new Error('save failed')));
    let failed = false;
    service.saveSelection(property, 'subject', true).subscribe({
      next: () => fail('Must not report success'),
      error: () => failed = true
    });
    expect(failed).toBeTrue();
  });

  it('does not write if the entity cannot be reloaded', () => {
    http.getEntity.and.returnValue(throwError(() => new Error('load failed')));
    service.saveSelection(property, 'subject', true).subscribe({error: () => {}});
    expect(http.saveChangesEntity).not.toHaveBeenCalled();
  });

  it('uses the current property identifier returned after entity versioning', () => {
    http.saveChangesEntity.and.returnValue(of({...entity, id: 'new-entity',
      properties: [{...property, id: 'new-property'}]}));
    service.saveSelection(property, 'subject', true).subscribe(result => {
      expect(result.id).toBe('new-property');
      expect(result.entityId).toBe('new-entity');
    });
  });

  it('only enables scalar first-level table columns', () => {
    expect(EntityOpenPropertySelection.isEligible(property)).toBeTrue();
    for (const change of [
      {tableColumn: false}, {multiple: true}, {multipleLookup: true},
      {structuredId: 'group1'}, {systemProperty: true}, {type: 'weakreference'}
    ]) {
      expect(EntityOpenPropertySelection.isEligible({...property, ...change})).toBeFalse();
    }
    for (const type of ['STRING', 'long', 'double', 'boolean', 'date']) {
      expect(EntityOpenPropertySelection.isEligible({...property, type})).toBeTrue();
    }
  });
});
