import {of, Subject, throwError} from 'rxjs';

import {SinergiaClientHttpService} from './sinergia-client-http.service';

describe('SinergiaClientHttpService folder children cache', () => {
  let service: SinergiaClientHttpService;
  let get: jasmine.Spy;

  beforeEach(() => {
    get = jasmine.createSpy('get');
    service = Object.create(SinergiaClientHttpService.prototype);
    (service as any)._http = {get, post: jasmine.createSpy('post'), delete: jasmine.createSpy('delete')};
    (service as any)._zcPathSrv = {getHierarchyChildrenWithCounts: (id: string) => `/children/${id}`};
    (service as any)._folderChildren = new Map();
  });

  it('shares one request between tree and panel for the same folder', () => {
    const response = new Subject<any>();
    get.and.returnValue(response);
    const results: any[] = [];
    service.getHierarchyChildrenWithCounts('a').subscribe(r => results.push(r));
    service.getHierarchyChildrenWithCounts('a').subscribe(r => results.push(r));
    response.next({data: {children: [], truncated: false}});
    expect(get).toHaveBeenCalledTimes(1);
    expect(results.length).toBe(2);
  });

  it('reuses a successful answer until it is invalidated', () => {
    get.and.callFake(() => of({data: {children: []}}));
    service.getHierarchyChildrenWithCounts('a').subscribe();
    service.getHierarchyChildrenWithCounts('a').subscribe();
    expect(get).toHaveBeenCalledTimes(1);
    service.invalidateFolderChildren();
    service.getHierarchyChildrenWithCounts('a').subscribe();
    expect(get).toHaveBeenCalledTimes(2);
  });

  it('does not keep errors in cache', () => {
    get.and.returnValues(throwError(() => ({status: 500})), of({data: {children: []}}));
    let failed = false;
    service.getHierarchyChildrenWithCounts('a').subscribe({error: () => failed = true});
    expect(failed).toBeTrue();
    service.getHierarchyChildrenWithCounts('a').subscribe();
    expect(get).toHaveBeenCalledTimes(2);
  });

  it('keeps different folders apart', () => {
    get.and.callFake(() => of({data: {children: []}}));
    service.getHierarchyChildrenWithCounts('a').subscribe();
    service.getHierarchyChildrenWithCounts('b').subscribe();
    expect(get).toHaveBeenCalledTimes(2);
  });

  describe('roots snapshot', () => {
    let token: string | undefined;

    beforeEach(() => {
      token = 't1';
      (service as any)._store = {getAuth: () => token};
      (service as any)._zcPathSrv.getHierarchyRootsAll = () => '/roots';
      (service as any)._rootsSnapshot = null;
    });

    it('serves the last roots only to the same user', () => {
      get.and.returnValue(of({data: {roots: [{id: '1'}], truncated: false}}));
      expect(service.getCachedFolderRoots()).toBeNull();
      service.getHierarchyRootsAll().subscribe();
      expect(service.getCachedFolderRoots()?.roots.length).toBe(1);
      token = 't2';
      expect(service.getCachedFolderRoots()).toBeNull();
      token = undefined;
      expect(service.getCachedFolderRoots()).toBeNull();
    });

    it('is dropped by mutations but kept when the page is entered', () => {
      get.and.returnValue(of({data: {roots: [], truncated: false}}));
      service.getHierarchyRootsAll().subscribe();
      service.invalidateFolderChildren(true);
      expect(service.getCachedFolderRoots()).not.toBeNull();
      service.invalidateFolderChildren();
      expect(service.getCachedFolderRoots()).toBeNull();
    });

    it('is dropped when a read fails', () => {
      get.and.returnValues(of({data: {roots: [], truncated: false}}), throwError(() => ({status: 500})));
      service.getHierarchyRootsAll().subscribe();
      service.getHierarchyRootsAll().subscribe({error: () => undefined});
      expect(service.getCachedFolderRoots()).toBeNull();
    });
  });
});
