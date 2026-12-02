import {of, Subject} from 'rxjs';

import {SinergiaFoldersPageComponent} from './sinergia-folders-page.component';
import {IFolderNode} from './sinergia-folders.models';

describe('SinergiaFoldersPageComponent ritorno sulla pagina', () => {
  let component: SinergiaFoldersPageComponent;
  let http: jasmine.SpyObj<any>;
  let tree: jasmine.SpyObj<any>;
  const folder = {id: 'folder-1', entityName: 'cartella'} as IFolderNode;

  beforeEach(() => {
    jasmine.clock().install();
    jasmine.clock().mockDate(new Date(2026, 10, 30, 10, 0, 0));
    http = jasmine.createSpyObj('SinergiaClientHttpService',
      ['invalidateFolderChildren', 'getHierarchyRootEntities', 'getEntities']);
    http.getHierarchyRootEntities.and.returnValue(of([{key: 'cartella'}, {key: 'fascicolo'}]));
    http.getEntities.and.returnValue(of([
      {name: 'cartella', creatable: '1', labelMultilingual: {it: 'Cartella'}},
      {name: 'fascicolo', creatable: '1', labelMultilingual: {it: 'Fascicolo'}}
    ]));
    tree = jasmine.createSpyObj('SinergiaFoldersTreeComponent', ['refresh']);
    component = new SinergiaFoldersPageComponent(
      http, {} as any, {getCurrentLanguage: () => 'it'} as any, {} as any, {} as any, {} as any, {} as any,
      {} as any, {} as any, {} as any, {setFolderPath: () => undefined} as any
    );
    (component as any).tree = tree;
    (component as any).destroy$ = new Subject<void>();
    (component as any).children$ = new Subject<IFolderNode>();
    (component as any).childOptions$ = new Subject<IFolderNode>();
    (component as any).selected = folder;
  });

  afterEach(() => jasmine.clock().uninstall());

  it('dopo un passaggio su un\'altra scheda rilegge configurazioni, albero e cartella selezionata', () => {
    const reloadedChildren: IFolderNode[] = [];
    (component as any).children$.subscribe((selected: IFolderNode) => reloadedChildren.push(selected));
    (component as any).configCache.set('cartella', of({name: 'cartella', creatable: '0'}));

    component.onWindowBlur();
    jasmine.clock().tick(10_000);
    component.onReturn();

    expect(http.invalidateFolderChildren).toHaveBeenCalledWith(true);
    expect(tree.refresh).toHaveBeenCalledTimes(1);
    expect(reloadedChildren).toEqual([folder]);
    // configurazione riletta dal server in un'unica richiesta, non quella vecchia in cache
    expect(http.getEntities).toHaveBeenCalledOnceWith('cartella,fascicolo');
    expect(component.createOptions.map(option => option.entityName)).toEqual(['cartella', 'fascicolo']);
  });

  it('non rilegge per un cambio di focus istantaneo né due volte di seguito', () => {
    component.onWindowBlur();
    jasmine.clock().tick(500);
    component.onReturn();
    expect(tree.refresh).not.toHaveBeenCalled();

    component.onWindowBlur();
    jasmine.clock().tick(3_000);
    component.onReturn();
    component.onWindowBlur();
    jasmine.clock().tick(3_000);
    component.onReturn();
    expect(tree.refresh).toHaveBeenCalledTimes(1);
  });

  it('senza uscita dalla pagina il focus non provoca riletture', () => {
    component.onReturn();
    expect(tree.refresh).not.toHaveBeenCalled();
  });

  it('conserva item completi per Cartelle senza mescolare permessi e campi dati', () => {
    const fullItem = {
      data: {itemId: 'doc-1', titolo: 'Documento'},
      sinergiaParentId: folder.id,
      sinergiaAncestors: [folder.id],
      permissions: {visible: ['folders']},
      actions: []
    };
    http.searchFolderContent = jasmine.createSpy().and.returnValue(of([fullItem]));
    let snapshot: any;
    (component as any).loadContentRows(folder, [
      {id: 'doc-1', entityName: 'documento', sinergiaFolder: false}
    ]).subscribe((value: any) => snapshot = value);
    expect(snapshot.items['doc-1']).toBe(fullItem);
    expect(snapshot.rows['doc-1']).toBe(fullItem.data);
    expect(snapshot.rows['doc-1'].permissions).toBeUndefined();
  });
});
