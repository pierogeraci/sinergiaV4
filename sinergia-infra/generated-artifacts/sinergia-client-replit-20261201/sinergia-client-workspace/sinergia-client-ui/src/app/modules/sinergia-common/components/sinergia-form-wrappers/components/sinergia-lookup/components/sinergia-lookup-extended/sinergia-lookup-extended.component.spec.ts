// Load the module first: deep component imports otherwise hit the legacy import cycle.
import '../../../../../../../../sinergia.module';
import { UntypedFormControl } from '@angular/forms';
import { SinergiaLookupExtendedComponent } from './sinergia-lookup-extended.component';

describe('SinergiaLookupExtendedComponent reference contract', () => {
  let component: SinergiaLookupExtendedComponent;
  let target: any;

  beforeEach(() => {
    component = new SinergiaLookupExtendedComponent(null, null, {
      getFieldValue: value => value?.repr?.it ?? value
    } as any);
    component.config = {
      multeplicity: 9, permissions: {writable: true, addable: true, removable: true},
      entityComponentWidget: {type: 'lookupMultiple'}
    } as any;
    component.formCtl = new UntypedFormControl([]);
    target = {entityComponentList: [
      {name: 'secret', entityComponentTableConfig: {lookupTableColumn: '0'}},
      {name: 'title', entityComponentTableConfig: {lookupTableColumn: '0'}}
    ]};
  });

  it('shows repr without enabling destination columns, including on repeated configuration', () => {
    const before = JSON.stringify(target);
    for (let i = 0; i < 2; i++) {
      component.setLookupMultipleReferenceTableConfiguration(target);
      expect(component.lookup.displayedColumns).toEqual(['repr', 'remove']);
      expect(Object.keys(component.lookup.tableConfig)).toEqual(['repr', 'remove']);
      expect(component.viewAsText({repr: {it: 'Progetto esistente'}})).toBe('Progetto esistente');
    }
    expect(JSON.stringify(target)).toBe(before);
  });

  it('uses only explicitly configured lookup columns', () => {
    target.entityComponentList[1].entityComponentTableConfig = {
      name: 'title', type: 'string', lookupTableColumn: '1'
    };
    component.setLookupMultipleReferenceTableConfiguration(target);
    expect(component.lookup.displayedColumns).toEqual(['title', 'remove']);
    expect(component.lookup.tableConfig.secret).toBeUndefined();
    expect(component.lookup.tableConfig.repr).toBeUndefined();
  });

  it('does not expose a remove action for a read-only reference', () => {
    component.config.permissions = {writable: false, addable: false, removable: false} as any;
    component.setLookupMultipleReferenceTableConfiguration(target);
    expect(component.lookup.displayedColumns).toEqual(['repr']);
  });

  for (const multiplicity of [1, 9]) {
    it(`retains reference identity through selection and reopening (multiplicity ${multiplicity})`, () => {
      component.config.multeplicity = multiplicity;
      const existing = {jcrUUID: 'old-id', repr: {it: 'Preesistente'}};
      component.lookup.source.data = [existing];
      component.formCtl.setValue([existing]);
      const selected = {jcrUUID: 'new-id', entityName: 'progetto', repr: {it: 'Progetto'}};
      component.selectItem({isUserInput: true} as any, selected);
      const persisted = JSON.parse(JSON.stringify(component.formCtl.value));
      expect(persisted.map(row => row.jcrUUID)).toEqual(
        multiplicity === 1 ? ['new-id'] : ['old-id', 'new-id']);
      // Same path used when the saved server value becomes the form input.
      const reopened = new UntypedFormControl(persisted);
      component.formCtl = reopened;
      component.ngOnChanges({formCtl: {currentValue: reopened, previousValue: null}} as any);
      expect(component.lookup.source.data).toEqual(persisted);
      expect(component.viewAsText(persisted[persisted.length - 1])).toBe('Progetto');
      component.ngOnDestroy();
    });
  }

  it('does not duplicate a preexisting multiple reference when selected again', () => {
    const existing = {jcrUUID: 'same-id', repr: {it: 'Progetto'}};
    component.lookup.source.data = [existing];
    component.formCtl.setValue([existing]);
    component.selectItem({isUserInput: true} as any, {...existing});
    expect(component.formCtl.value).toEqual([existing]);
  });

  it('ignores programmatic option selection', () => {
    component.selectItem({isUserInput: false} as any, {jcrUUID: 'not-selected'});
    expect(component.formCtl.value).toEqual([]);
  });
});
