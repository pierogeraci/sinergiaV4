import {SinergiaFoldersPageComponent} from './sinergia-folders-page.component';
import {SinergiaFolderContentsComponent} from './components/sinergia-folder-contents/sinergia-folder-contents.component';
import {folderPlacementOf} from './sinergia-folders.models';

describe('Collocazione di una riga nella cartella aperta', () => {
  it('è principale se la cartella aperta è il padre della riga', () => {
    expect(folderPlacementOf({data: {}, sinergiaParentId: 'f1'}, 'f1')).toBe('PRIMARY');
  });

  it('è un collegamento se il padre è un\'altra cartella o manca', () => {
    expect(folderPlacementOf({data: {}, sinergiaParentId: 'f2'}, 'f1')).toBe('LINK');
    expect(folderPlacementOf({data: {}, sinergiaParentId: null}, 'f1')).toBe('LINK');
    expect(folderPlacementOf({data: {}}, 'f1')).toBe('LINK');
  });

  it('senza l\'item letto vale la principale: decide il server', () => {
    expect(folderPlacementOf(null, 'f1')).toBe('PRIMARY');
    expect(folderPlacementOf(undefined, 'f1')).toBe('PRIMARY');
  });

  it('il segno «collegato» compare solo con cartella e item noti', () => {
    const isLinked = SinergiaFolderContentsComponent.prototype.isLinked;
    const row: any = {id: 'd1', entityName: 'nota', title: 'N'};
    const linked = {d1: {data: {}, sinergiaParentId: 'f2'}};
    expect(isLinked.call({folderId: 'f1', fullItems: linked}, row)).toBeTrue();
    expect(isLinked.call({folderId: 'f1', fullItems: {d1: {data: {}, sinergiaParentId: 'f1'}}}, row)).toBeFalse();
    expect(isLinked.call({folderId: 'f1', fullItems: null}, row)).toBeFalse();
    expect(isLinked.call({folderId: null, fullItems: linked}, row)).toBeFalse();
  });

  describe('«Cancella cartella» con soli documenti collegati', () => {
    const del = SinergiaFoldersPageComponent.prototype.canDeleteFolder;
    const base = (children: any[], items: any): any => ({
      selected: {id: 'f1'}, children, contentItems: items, childrenLoading: false, childrenError: false,
      childrenTruncated: false, item: {actions: [{actionType: 'ELIMINA'}]},
      hasPrimaryContent: (SinergiaFoldersPageComponent.prototype as any).hasPrimaryContent
    });

    it('vuota o con soli collegati: consentita', () => {
      expect(del.call(base([], null))).toBeTrue();
      expect(del.call(base([{id: 'd1'}], {d1: {sinergiaParentId: 'f2'}}))).toBeTrue();
    });

    it('con un principale, una sottocartella o un item non letto: negata', () => {
      expect(del.call(base([{id: 'd1'}], {d1: {sinergiaParentId: 'f1'}}))).toBeFalse();
      expect(del.call(base([{id: 'd1'}, {id: 'd2'}], {d1: {sinergiaParentId: 'f2'}, d2: {sinergiaParentId: 'f1'}}))).toBeFalse();
      expect(del.call(base([{id: 's1', sinergiaFolder: true}], {s1: {sinergiaParentId: 'f2'}}))).toBeFalse();
      expect(del.call(base([{id: 'd1'}], null))).toBeFalse();
      expect(del.call(base([{id: 'd1'}], {}))).toBeFalse();
    });
  });
});
