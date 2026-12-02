import {Subject, of} from 'rxjs';

import {SinergiaFolderPathService} from './sinergia-folder-path.service';

describe('SinergiaFolderPathService', () => {
  let service: SinergiaFolderPathService;
  let breadcrumb: jasmine.Spy;
  let changes: Subject<void>;
  let auth: {access_token: string; user: any; profiles: any};

  const crumbs = (...ids: string[]) => ids.map(id => ({id, entityName: 'folder', title: 'T' + id}));

  beforeEach(() => {
    breadcrumb = jasmine.createSpy('breadcrumb').and.callFake((id: string) => of(crumbs('r', id)));
    changes = new Subject<void>();
    auth = {access_token: 't1', user: {id: 1}, profiles: null};
    service = new SinergiaFolderPathService(
      {getHierarchyBreadcrumb: breadcrumb, folderChanges$: changes.asObservable()} as any,
      {getAuth: (key: string) => (auth as any)[key]} as any);
  });

  it('returns an empty path with no request when there is no parent', () => {
    let result: any;
    service.pathFor(undefined).subscribe(r => result = r);
    service.pathFor('').subscribe();
    expect(result).toEqual([]);
    expect(breadcrumb).not.toHaveBeenCalled();
  });

  it('reads each parent once and reuses the cached path', () => {
    service.pathFor('a').subscribe();
    service.pathFor('a').subscribe();
    expect(breadcrumb).toHaveBeenCalledTimes(1);
  });

  it('shares a pending request', () => {
    const response = new Subject<any>();
    breadcrumb.and.returnValue(response);
    const results: any[] = [];
    service.pathFor('a').subscribe(r => results.push(r));
    service.pathFor('a').subscribe(r => results.push(r));
    response.next(crumbs('r', 'a'));
    expect(breadcrumb).toHaveBeenCalledTimes(1);
    expect(results.length).toBe(2);
  });

  it('limits parallel requests to 4', () => {
    const pending = new Map<string, Subject<any>>();
    breadcrumb.and.callFake((id: string) => { const s = new Subject<any>(); pending.set(id, s); return s; });
    ['a', 'b', 'c', 'd', 'e', 'f'].forEach(id => service.pathFor(id).subscribe());
    expect(breadcrumb).toHaveBeenCalledTimes(4);
    pending.get('a')!.next(crumbs('r', 'a'));
    pending.get('a')!.complete();
    expect(breadcrumb).toHaveBeenCalledTimes(5);
  });

  it('rejects a partial path when it does not match the ancestors', () => {
    breadcrumb.and.returnValue(of([{id: 'a', entityName: 'folder', title: 'A'}]));
    let result: any = 'x';
    service.pathFor('a', ['r', 'a']).subscribe(r => result = r);
    expect(result).toBeNull();
  });

  it('does not keep errors in the cache', () => {
    breadcrumb.and.returnValue(of(null));
    let result: any = 'x';
    service.pathFor('a').subscribe(r => result = r);
    expect(result).toBeNull();
    breadcrumb.and.callFake((id: string) => of(crumbs('r', id)));
    service.pathFor('a').subscribe(r => result = r);
    expect(result.length).toBe(2);
  });

  it('drops cached paths after a folder change', () => {
    service.pathFor('a').subscribe();
    changes.next();
    service.pathFor('a').subscribe();
    expect(breadcrumb).toHaveBeenCalledTimes(2);
  });

  it('does not store an answer that arrives after a folder change', () => {
    const response = new Subject<any>();
    breadcrumb.and.returnValue(response);
    service.pathFor('a').subscribe();
    changes.next();
    response.next(crumbs('r', 'a'));
    breadcrumb.and.callFake((id: string) => of(crumbs('r', id)));
    service.pathFor('a').subscribe();
    expect(breadcrumb).toHaveBeenCalledTimes(2);
  });

  it('does not reuse paths after a change of token, user or profile', () => {
    service.pathFor('a').subscribe();
    auth.access_token = 't2';
    service.pathFor('a').subscribe();
    auth.user = {id: 2};
    service.pathFor('a').subscribe();
    expect(breadcrumb).toHaveBeenCalledTimes(3);
  });
});
