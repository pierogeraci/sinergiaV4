import {of} from 'rxjs';

import {SinergiaFoldersTreeComponent} from './sinergia-folders-tree.component';
import {IFolderChildrenResponse, IFolderNode, IFolderRootsResponse} from '../../sinergia-folders.models';

const node = (id: string, entityName = 'cartella', extra: Partial<IFolderNode> = {}): IFolderNode =>
  ({id, entityName, title: id, sinergiaFolder: true, folderCount: 1, ...extra});

const roots = (...nodes: IFolderNode[]): IFolderRootsResponse => ({roots: nodes, truncated: false, truncatedEntities: []});

const flush = () => new Promise(resolve => setTimeout(resolve));

describe('SinergiaFoldersTreeComponent refresh', () => {
  let http: jasmine.SpyObj<any>;
  let tree: SinergiaFoldersTreeComponent;
  let rootsResponse: IFolderRootsResponse;
  let children: Record<string, IFolderChildrenResponse>;
  let entities: any[];
  let language: string;

  beforeEach(() => {
    rootsResponse = roots(node('a'), node('b'));
    children = {a: {children: [node('a1')], truncated: false}, a1: {children: [], truncated: false}};
    entities = [];
    language = 'it';
    http = jasmine.createSpyObj('SinergiaClientHttpService',
      ['getCachedFolderRoots', 'getHierarchyRootsAll', 'getHierarchyChildrenWithCounts', 'getHierarchyRootEntities']);
    http.getHierarchyRootEntities.and.callFake(() => of(entities));
    http.getCachedFolderRoots.and.returnValue(null);
    http.getHierarchyRootsAll.and.callFake(() => of(rootsResponse));
    http.getHierarchyChildrenWithCounts.and.callFake((id: string) => of(children[id]));
    tree = new SinergiaFoldersTreeComponent(
      http,
      {getClientInitConfig: () => []} as any,
      {getCurrentLanguage: () => language} as any,
      {nativeElement: document.createElement('div')} as any
    );
  });

  it('mostra l’etichetta plurale dell’entità nella lingua attiva', async () => {
    entities = [{
      key: 'communication2',
      labelMultilingual: {it: 'Comunicazioni', en: 'Communications'}
    }];
    rootsResponse = roots(node('c1', 'communication2'));
    tree.loadRoots();
    await flush();
    expect(tree.groups[0].label).toBe('Comunicazioni');

    language = 'en';
    tree.loadRoots();
    await flush();
    expect(tree.groups[0].label).toBe('Communications');
  });

  it('rilegge le etichette anche quando le radici in cache sono identiche', async () => {
    rootsResponse = roots(node('c1', 'communication'));
    http.getCachedFolderRoots.and.returnValue(rootsResponse);
    entities = [{key: 'communication', labelMultilingual: {it: 'Comunicazioni', en: 'Communications'}}];
    tree.loadRoots(true);
    await flush();
    expect(tree.groups[0].label).toBe('Comunicazioni');
    entities = [{key: 'communication', labelMultilingual: {it: 'Nuove comunicazioni', en: 'New communications'}}];
    tree.refresh();
    await flush();
    expect(tree.groups[0].label).toBe('Nuove comunicazioni');
  });

  it('mostra una nuova entità cartella e una nuova sottocartella senza richiudere quelle aperte', async () => {
    tree.loadRoots();
    await flush();
    const a = tree.groups[0].roots.find(entry => entry.node.id === 'a');
    tree.toggle(a);
    await flush();
    expect(a.expanded).toBeTrue();
    expect(a.children.map(entry => entry.node.id)).toEqual(['a1']);

    // dati cambiati altrove: nuova entità cartella (Admin) e nuova sottocartella (Client)
    rootsResponse = roots(node('a', 'cartella', {childCount: 2}), node('b'), node('f1', 'fascicolo'));
    children = {...children, a: {children: [node('a1'), node('a2')], truncated: false}};

    tree.refresh();
    await flush();
    await flush();

    expect(tree.groups.map(group => group.entityName).sort()).toEqual(['cartella', 'fascicolo']);
    const refreshedA = tree.groups.find(group => group.entityName === 'cartella').roots.find(entry => entry.node.id === 'a');
    expect(refreshedA).toBe(a);
    expect(refreshedA.expanded).toBeTrue();
    expect(refreshedA.node.childCount).toBe(2);
    expect(refreshedA.children.map(entry => entry.node.id)).toEqual(['a1', 'a2']);
  });

  it('toglie le cartelle che non esistono più', async () => {
    tree.loadRoots();
    await flush();

    rootsResponse = roots(node('a'));
    tree.refresh();
    await flush();

    expect(tree.groups[0].roots.map(entry => entry.node.id)).toEqual(['a']);
  });
});
