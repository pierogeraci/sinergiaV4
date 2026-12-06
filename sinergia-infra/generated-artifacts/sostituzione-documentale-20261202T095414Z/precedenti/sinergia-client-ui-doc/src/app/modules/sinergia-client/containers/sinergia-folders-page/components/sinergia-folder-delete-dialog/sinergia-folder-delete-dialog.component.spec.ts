import {of, throwError} from 'rxjs';
import {SinergiaFolderDeleteDialogComponent} from './sinergia-folder-delete-dialog.component';

describe('SinergiaFolderDeleteDialogComponent', () => {
  const data: any = {folder: {id: 'f1', entityName: 'pratica', title: 'P'}, path: 'A › P'};
  let http: jasmine.SpyObj<any>;
  let ref: jasmine.SpyObj<any>;
  let component: SinergiaFolderDeleteDialogComponent;

  beforeEach(() => {
    http = jasmine.createSpyObj('http', ['deleteEmptyHierarchyFolder']);
    ref = jasmine.createSpyObj('ref', ['close']);
    const translate: any = {instant: (key: string) => key};
    component = new SinergiaFolderDeleteDialogComponent(data, ref, http, translate);
  });

  it('cancella la cartella vuota e chiude con true', () => {
    http.deleteEmptyHierarchyFolder.and.returnValue(of({}));
    component.confirm();
    expect(http.deleteEmptyHierarchyFolder).toHaveBeenCalledWith('f1', 'pratica');
    expect(ref.close).toHaveBeenCalledWith(true);
  });

  it('su 409 (non più vuota o non consentito) resta aperto con il messaggio dedicato', () => {
    http.deleteEmptyHierarchyFolder.and.returnValue(throwError(() => ({status: 409, body: null})));
    component.confirm();
    expect(component.saveError).toBe('sinergia-client.folders.delete.error-409');
    expect(ref.close).not.toHaveBeenCalled();
  });

  it('su altri errori mostra il messaggio generico', () => {
    http.deleteEmptyHierarchyFolder.and.returnValue(throwError(() => ({status: 403, body: null})));
    component.confirm();
    expect(component.saveError).toBe('sinergia-client.folders.delete.error');
    expect(component.saving).toBeFalse();
  });
});
