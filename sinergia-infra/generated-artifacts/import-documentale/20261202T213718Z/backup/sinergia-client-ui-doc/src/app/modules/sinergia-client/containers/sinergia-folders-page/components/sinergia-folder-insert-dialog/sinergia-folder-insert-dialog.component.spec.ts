import {fakeAsync, tick} from '@angular/core/testing';
import {of, throwError} from 'rxjs';
import {SinergiaFolderInsertDialogComponent} from './sinergia-folder-insert-dialog.component';

describe('SinergiaFolderInsertDialogComponent', () => {
  const data: any = {folder: {id: 'f1', entityName: 'pratica', title: 'P'}, typeLabels: {nota: 'Nota'}};
  let http: jasmine.SpyObj<any>;
  let ref: jasmine.SpyObj<any>;
  let component: SinergiaFolderInsertDialogComponent;

  const candidate = (parent: string | null) => ({id: 'd1', entityName: 'nota', title: 'N', currentParentId: parent});

  beforeEach(() => {
    http = jasmine.createSpyObj('http', ['searchHierarchyInsertCandidates', 'getHierarchyBreadcrumb', 'moveHierarchyItem']);
    ref = jasmine.createSpyObj('ref', ['close']);
    const translate: any = {instant: (key: string) => key};
    component = new SinergiaFolderInsertDialogComponent(data, ref, http, translate);
    component.ngOnInit();
  });

  afterEach(() => component.ngOnDestroy());

  it('non cerca con meno di 2 caratteri', fakeAsync(() => {
    component.onQuery('a');
    tick(400);
    expect(http.searchHierarchyInsertCandidates).not.toHaveBeenCalled();
    expect(component.queryTooShort()).toBeTrue();
  }));

  it('cerca dopo il debounce e scarta risultati senza id o tipo', fakeAsync(() => {
    http.searchHierarchyInsertCandidates.and.returnValue(of({
      results: [candidate(null), {id: '', entityName: 'nota', title: 'x', currentParentId: null}], truncated: true
    }));
    component.onQuery('fat');
    tick(400);
    expect(http.searchHierarchyInsertCandidates).toHaveBeenCalledWith('f1', 'fat');
    expect(component.results?.length).toBe(1);
    expect(component.truncated).toBeTrue();
  }));

  it('un errore di ricerca è esplicito', fakeAsync(() => {
    http.searchHierarchyInsertCandidates.and.returnValue(throwError(() => new Error('x')));
    component.onQuery('fat');
    tick(400);
    expect(component.searchError).toBeTrue();
    expect(component.results).toBeNull();
  }));

  it('documento senza cartella: nessuna lettura del percorso', () => {
    component.choose(candidate(null));
    expect(component.location).toBe('none');
    expect(http.getHierarchyBreadcrumb).not.toHaveBeenCalled();
  });

  it('documento in altra cartella: mostra il percorso solo se coerente', () => {
    http.getHierarchyBreadcrumb.and.returnValue(of([{id: 'x', title: 'A'}, {id: 'p9', title: 'B'}]));
    component.choose(candidate('p9'));
    expect(component.location).toBe('known');
    expect(component.locationPath).toBe('A › B');
  });

  it('percorso incoerente o in errore: posizione sconosciuta', () => {
    http.getHierarchyBreadcrumb.and.returnValue(of([{id: 'altro', title: 'A'}]));
    component.choose(candidate('p9'));
    expect(component.location).toBe('unknown');
    http.getHierarchyBreadcrumb.and.returnValue(throwError(() => new Error('x')));
    component.choose(candidate('p9'));
    expect(component.location).toBe('unknown');
    expect(component.locationPath).toBe('');
  });

  it('conferma sposta nella cartella indicando il padre atteso e chiude con l\'esito', () => {
    http.moveHierarchyItem.and.returnValue(of({}));
    component.choose(candidate(null));
    component.confirm();
    expect(http.moveHierarchyItem).toHaveBeenCalledWith('d1', 'nota', 'f1', '');
    expect(ref.close).toHaveBeenCalledWith({item: candidate(null), previousParentId: null});
  });

  it('su 409 resta aperto con il messaggio di conflitto', () => {
    http.moveHierarchyItem.and.returnValue(throwError(() => ({status: 409, body: null})));
    component.choose(candidate(null));
    component.confirm();
    expect(component.saveError).toBe('sinergia-client.folders.insert.error-409');
    expect(ref.close).not.toHaveBeenCalled();
  });

  it('non conferma finché la posizione è in lettura', () => {
    component.chosen = candidate('p9');
    component.location = 'loading';
    component.confirm();
    expect(http.moveHierarchyItem).not.toHaveBeenCalled();
  });

  it('Indietro torna alla ricerca', () => {
    component.choose(candidate(null));
    component.back();
    expect(component.chosen).toBeNull();
  });
});
