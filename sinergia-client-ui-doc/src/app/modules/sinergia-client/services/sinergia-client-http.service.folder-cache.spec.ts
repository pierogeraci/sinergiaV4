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
});
