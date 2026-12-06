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
    http = jasmine.createSpyObj('http', ['searchHierarchyInsertCandidates', 'getHierarchyBreadcrumb', 'moveHierarchyItem', 'linkHierarchyItem']);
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
    expect(ref.close).toHaveBeenCalledWith({item: candidate(null), mode: 'move', previousParentId: null});
    expect(http.linkHierarchyItem).not.toHaveBeenCalled();
  });

  it('propone «Collega qui» se il documento è già in una cartella, «Sposta qui» se non lo è', () => {
    http.getHierarchyBreadcrumb.and.returnValue(of([{id: 'p9', title: 'B'}]));
    component.choose(candidate('p9'));
    expect(component.mode).toBe('link');
    component.choose(candidate(null));
    expect(component.mode).toBe('move');
  });

  it('«Collega qui» collega senza spostare e non indica una cartella di provenienza', () => {
    http.getHierarchyBreadcrumb.and.returnValue(of([{id: 'p9', title: 'B'}]));
    http.linkHierarchyItem.and.returnValue(of({}));
    component.choose(candidate('p9'));
    component.confirm();
    expect(http.linkHierarchyItem).toHaveBeenCalledWith('d1', 'f1');
    expect(http.moveHierarchyItem).not.toHaveBeenCalled();
    expect(ref.close).toHaveBeenCalledWith({item: candidate('p9'), mode: 'link', previousParentId: null});
  });

  it('«Sposta qui» su un documento già in una cartella sposta e indica da dove è stato tolto', () => {
    http.getHierarchyBreadcrumb.and.returnValue(of([{id: 'p9', title: 'B'}]));
    http.moveHierarchyItem.and.returnValue(of({}));
    component.choose(candidate('p9'));
    component.setMode('move');
    component.confirm();
    expect(http.moveHierarchyItem).toHaveBeenCalledWith('d1', 'nota', 'f1', 'p9');
    expect(ref.close).toHaveBeenCalledWith({item: candidate('p9'), mode: 'move', previousParentId: 'p9'});
  });

  it('un collegamento rifiutato resta aperto con il messaggio del collegamento', () => {
    http.linkHierarchyItem.and.returnValue(throwError(() => ({status: 409, body: null})));
    component.choose(candidate(null));
    component.setMode('link');
    component.confirm();
    expect(component.saveError).toBe('sinergia-client.folders.insert.link-error-409');
    http.linkHierarchyItem.and.returnValue(throwError(() => ({status: 500, body: null})));
    component.confirm();
    expect(component.saveError).toBe('sinergia-client.folders.insert.link-error');
    expect(ref.close).not.toHaveBeenCalled();
  });

  it('la scelta non cambia durante il salvataggio', () => {
    component.choose(candidate(null));
    component.saving = true;
    component.setMode('link');
    expect(component.mode).toBe('move');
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
