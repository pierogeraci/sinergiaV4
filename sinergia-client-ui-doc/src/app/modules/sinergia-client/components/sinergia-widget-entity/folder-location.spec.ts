import {of, Subject, Subscription, throwError} from 'rxjs';
import {SinergiaWidgetEntityComponent} from './sinergia-widget-entity.component';

describe('Folder list location column', () => {
  let component: any;
  let breadcrumb: jasmine.Spy;

  beforeEach(() => {
    // Exercise the folder-specific methods without initializing the unrelated table/dialog services.
    component = Object.create(SinergiaWidgetEntityComponent.prototype);
    component.showFolderTree = true;
    component.folderLocations = new Map<string, string>();
    component.folderLocationRequests = new Subscription();
    component._zUtilitiesSrv = {getObjValue: (label: any) => label.it};
    breadcrumb = jasmine.createSpy('getHierarchyBreadcrumb');
    component._zClientHttpSrv = {getHierarchyBreadcrumb: breadcrumb};
  });

  afterEach(() => component.folderLocationRequests.unsubscribe());

  it('shows the entity label for a root without requesting a parent', () => {
    component.resolveFolderLocations([{sinergiaParentId: null}]);
    expect(component.folderLocationMatches({
      sinergiaParentId: null, data: {entityLabelMultilingual: {it: 'Archivio', en: 'Archive'}}
    })).toEqual(['Archivio']);
    expect(breadcrumb).not.toHaveBeenCalled();
  });

  it('uses the visible parent title, requesting a shared parent only once', () => {
    const pending = new Subject<any>();
    breadcrumb.and.returnValue(pending);
    component.resolveFolderLocations([{sinergiaParentId: 'parent'}, {sinergiaParentId: 'parent'}]);
    expect(breadcrumb).toHaveBeenCalledTimes(1);
    expect(component.folderLocationMatches({sinergiaParentId: 'parent'})).toEqual([]);

    pending.next([{id: 'parent', title: 'Contratti'}]);
    pending.complete();
    expect(component.folderLocationMatches({sinergiaParentId: 'parent'})).toEqual(['Contratti']);
  });

  it('does not show an id or title for a parent that cannot be read', () => {
    breadcrumb.and.returnValue(throwError(() => new Error('not authorized')));
    component.resolveFolderLocations([{sinergiaParentId: 'parent'}]);
    expect(component.folderLocationMatches({sinergiaParentId: 'parent'})).toEqual([]);
  });

  it('does not resolve parents outside the folder list', () => {
    breadcrumb.and.returnValue(of([{id: 'parent', title: 'Contratti'}]));
    component.showFolderTree = false;
    component.resolveFolderLocations([{sinergiaParentId: 'parent'}]);
    expect(breadcrumb).not.toHaveBeenCalled();
  });
});