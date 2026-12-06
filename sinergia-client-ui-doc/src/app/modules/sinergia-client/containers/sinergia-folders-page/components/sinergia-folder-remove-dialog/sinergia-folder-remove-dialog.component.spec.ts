import {of, throwError} from 'rxjs';
import {SinergiaFolderRemoveDialogComponent} from './sinergia-folder-remove-dialog.component';

describe('SinergiaFolderRemoveDialogComponent', () => {
  const data: any = {
    folder: {id: 'f1', entityName: 'pratica', title: 'P'},
    item: {id: 'd1', entityName: 'nota', title: 'N'},
    typeLabel: 'Nota',
    placement: 'PRIMARY'
  };
  let http: jasmine.SpyObj<any>;
  let ref: jasmine.SpyObj<any>;
  let component: SinergiaFolderRemoveDialogComponent;

  beforeEach(() => {
    http = jasmine.createSpyObj('http', ['removeFromHierarchyFolder']);
    ref = jasmine.createSpyObj('ref', ['close']);
    const translate: any = {instant: (key: string) => key};
    component = new SinergiaFolderRemoveDialogComponent(data, ref, http, translate);
  });

  it('collocazione principale: toglie confermando la principale', () => {
    http.removeFromHierarchyFolder.and.returnValue(of({}));
    component.confirm();
    expect(http.removeFromHierarchyFolder).toHaveBeenCalledWith('d1', 'nota', 'f1', 'PRIMARY');
    expect(component.isLink()).toBeFalse();
    expect(ref.close).toHaveBeenCalledWith(true);
  });

  it('collegamento: toglie indicando che l\'utente ha confermato il solo collegamento', () => {
    http.removeFromHierarchyFolder.and.returnValue(of({removed: 'LINK'}));
    const linked = new SinergiaFolderRemoveDialogComponent({...data, placement: 'LINK'}, ref, http, {instant: (key: string) => key} as any);
    expect(linked.isLink()).toBeTrue();
    linked.confirm();
    expect(http.removeFromHierarchyFolder).toHaveBeenCalledWith('d1', 'nota', 'f1', 'LINK');
    expect(ref.close).toHaveBeenCalledWith(true);
  });

  it('su 409 mostra il messaggio di conflitto e resta aperto', () => {
    http.removeFromHierarchyFolder.and.returnValue(throwError(() => ({status: 409, body: null})));
    component.confirm();
    expect(component.saveError).toBe('sinergia-client.folders.remove.error-409');
    expect(component.saving).toBeFalse();
    expect(ref.close).not.toHaveBeenCalled();
  });

  it('su altri errori mostra il messaggio generico', () => {
    http.removeFromHierarchyFolder.and.returnValue(throwError(() => ({status: 500, body: null})));
    component.confirm();
    expect(component.saveError).toBe('sinergia-client.folders.remove.error');
  });

  it('non invia due volte mentre salva e non chiude durante il salvataggio', () => {
    component.saving = true;
    component.confirm();
    component.close();
    expect(http.removeFromHierarchyFolder).not.toHaveBeenCalled();
    expect(ref.close).not.toHaveBeenCalled();
  });

  it('Annulla chiude con false', () => {
    component.close();
    expect(ref.close).toHaveBeenCalledWith(false);
  });
});
