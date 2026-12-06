import '../../../../../../sinergia.module';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {cloneDeep} from 'lodash';
import {SinergiaItemDetailsComponent} from './sinergia-item-details.component';
import {CanLeaveItemGuard} from '../../../../services/guards/can-leave-item.guard';

describe('Saved item form baseline', () => {
  let component: any;
  let snapshots: any;
  let guard: CanLeaveItemGuard;
  const route = {params: {id: 'navigation'}} as any;

  beforeEach(() => {
    const saved = {data: {jcrUUID: 'project', titolo: 'Saved', descrizione: null,
      date: '2026-10-04T12:00:00.000Z', sinergiaFileAsset: {}}};
    snapshots = {original: cloneDeep(saved), current: cloneDeep(saved)};
    const store: any = {
      getItemStore: (key: string) => snapshots[key],
      setItemStore: (key: string, value: any) => snapshots[key] = cloneDeep(value),
      resetStoreItemQueue: jasmine.createSpy('resetStoreItemQueue'),
      store: {clientState: {queue: {navigation: {
        activePath: 'item/navigation', itemState: {itemStore: snapshots}
      }}}}
    };
    component = Object.create(SinergiaItemDetailsComponent.prototype);
    component._zStoreSrv = store;
    component.itemData = cloneDeep(saved);
    component.item = {properties: {asset: {
      componentType: 'containedEntity', type: 'asset', labelMultilingual: {it: 'Asset'}
    }}};
    component.sinergiaForm = new UntypedFormGroup({
      titolo: new UntypedFormControl('Saved'),
      descrizione: new UntypedFormControl(''),
      date: new UntypedFormControl(new Date(saved.data.date)),
      asset: new UntypedFormControl([])
    });
    guard = new CanLeaveItemGuard({hasPathUUID: () => true} as any, {} as any);
    spyOn(guard, 'confirmLeaveItem').and.returnValue(Promise.resolve(false));
  });

  function leave(): any {
    return guard.canDeactivate(component, route, {} as any, {url: '/client/list'} as any);
  }

  it('does not warn for widget normalization after loading a saved item', () => {
    component.initializePristineFormSnapshot();
    expect(snapshots.original.data).toEqual(snapshots.current.data);
    expect(snapshots.original.data.descrizione).toBe('');
    expect(snapshots.original.data.date instanceof Date).toBeTrue();
    expect(snapshots.original.data.sinergiaFileAsset.asset.assetList).toEqual([]);
    expect(leave()).toBeTrue();
    expect(guard.confirmLeaveItem).not.toHaveBeenCalled();
  });

  it('still warns for a new edit after the saved baseline is established', () => {
    component.initializePristineFormSnapshot();
    component.sinergiaForm.get('titolo').setValue('Unsaved');
    component.storeCurrentFormValues();
    leave();
    expect(guard.confirmLeaveItem).toHaveBeenCalled();
    expect(snapshots.original.data.titolo).toBe('Saved');
  });

  it('does not absorb unsaved data restored from navigation history', () => {
    snapshots.current.data.titolo = 'Restored unsaved edit';
    component.itemData = cloneDeep(snapshots.current);
    component.sinergiaForm.get('titolo').setValue('Restored unsaved edit');
    component.initializePristineFormSnapshot();
    expect(snapshots.original.data.titolo).toBe('Saved');
    leave();
    expect(guard.confirmLeaveItem).toHaveBeenCalled();
  });

  it('preserves user input entered before all fieldsets finish initializing', () => {
    component.sinergiaForm.get('titolo').setValue('Early edit');
    component.sinergiaForm.get('titolo').markAsDirty();
    component.initializePristineFormSnapshot();
    expect(snapshots.original.data.titolo).toBe('Saved');
    leave();
    expect(guard.confirmLeaveItem).toHaveBeenCalled();
  });

  it('keeps original/current snapshots independent', () => {
    component.initializePristineFormSnapshot();
    snapshots.current.data.sinergiaFileAsset.asset.assetList.push({id: 'new-asset'});
    expect(snapshots.original.data.sinergiaFileAsset.asset.assetList).toEqual([]);
    leave();
    expect(guard.confirmLeaveItem).toHaveBeenCalled();
  });

  it('keeps custom preloading changes outside the saved baseline', () => {
    component.initializePristineFormSnapshot();
    component.sinergiaForm.get('titolo').setValue('Changed by custom script');
    component.storeCurrentFormValues();
    leave();
    expect(guard.confirmLeaveItem).toHaveBeenCalled();
  });

  it('does not mark a new or failed-to-load item as saved without an original snapshot', () => {
    snapshots.original = undefined;
    component.initializePristineFormSnapshot();
    expect(snapshots.original).toBeUndefined();
    leave();
    expect(guard.confirmLeaveItem).toHaveBeenCalled();
  });
});