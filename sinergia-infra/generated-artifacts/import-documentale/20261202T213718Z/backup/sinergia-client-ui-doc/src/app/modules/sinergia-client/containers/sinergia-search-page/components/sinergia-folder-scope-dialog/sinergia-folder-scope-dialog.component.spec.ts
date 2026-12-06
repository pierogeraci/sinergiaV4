import {MatDialogRef} from '@angular/material/dialog';
import {FOLDER_SCOPE_MAX, IFolderScopeEntry, SinergiaFolderScopeDialogComponent} from './sinergia-folder-scope-dialog.component';
import {SinergiaFoldersTreeComponent} from '../../../sinergia-folders-page/components/sinergia-folders-tree/sinergia-folders-tree.component';
import {IFolderNode} from '../../../sinergia-folders-page/sinergia-folders.models';

const folder = (id: string, title = 'C' + id): IFolderNode => ({id, entityName: 'cartella', title, sinergiaFolder: true});

describe('SinergiaFolderScopeDialogComponent', () => {
  let closed: IFolderScopeEntry[] | undefined | 'open';
  const create = (selected: IFolderScopeEntry[] = []) => {
    closed = 'open';
    const ref = {close: (value: IFolderScopeEntry[] | undefined) => closed = value} as unknown as MatDialogRef<SinergiaFolderScopeDialogComponent, IFolderScopeEntry[]>;
    return new SinergiaFolderScopeDialogComponent({selected}, ref);
  };

  it('parte dalle cartelle già scelte, senza doppioni', () => {
    const dialog = create([folder('a'), folder('a'), folder('b')]);
    expect(dialog.selected.map(e => e.id)).toEqual(['a', 'b']);
    expect([...dialog.checkedIds]).toEqual(['a', 'b']);
  });

  it('spunta e toglie nell\'ordine di scelta, aggiornando il Set passato all\'albero', () => {
    const dialog = create();
    const before = dialog.checkedIds;
    dialog.toggle(folder('x'));
    dialog.toggle(folder('y'));
    expect(dialog.checkedIds).not.toBe(before);
    dialog.toggle(folder('x'));
    expect(dialog.selected.map(e => e.id)).toEqual(['y']);
    dialog.remove('y');
    expect(dialog.selected).toEqual([]);
  });

  it('non supera il limite del motore', () => {
    const dialog = create();
    for (let i = 0; i < FOLDER_SCOPE_MAX + 5; i++) {
      dialog.toggle(folder(String(i)));
    }
    expect(dialog.selected.length).toBe(FOLDER_SCOPE_MAX);
    expect(dialog.limitReached).toBeTrue();
    dialog.remove('0');
    expect(dialog.limitReached).toBeFalse();
  });

  it('Applica restituisce le cartelle; senza cartelle non chiude', () => {
    const dialog = create();
    dialog.apply();
    expect(closed).toBe('open');
    dialog.toggle(folder('k', 'Contratti'));
    dialog.apply();
    expect(closed).toEqual([{id: 'k', entityName: 'cartella', title: 'Contratti'}]);
  });

  it('Annulla chiude senza risultato', () => {
    const dialog = create([folder('a')]);
    dialog.clear();
    dialog.close();
    expect(closed).toBeUndefined();
  });
});

describe('SinergiaFoldersTreeComponent a scelta multipla', () => {
  let tree: SinergiaFoldersTreeComponent;
  let toggled: string[];
  let selected: string[];
  const entry = (id: string) => ({
    node: folder(id), expanded: false, loading: false, loaded: true, loadError: false, truncated: false, children: []
  });

  beforeEach(() => {
    tree = new SinergiaFoldersTreeComponent({} as any, {} as any, {} as any,
      {nativeElement: document.createElement('div')} as any);
    tree.multiSelect = true;
    toggled = [];
    selected = [];
    tree.folderToggled.subscribe(node => toggled.push(node.id));
    tree.folderSelected.subscribe(node => selected.push(node.id));
  });

  it('il clic spunta senza selezionare la cartella', () => {
    tree.toggleCheck(entry('a'));
    expect(toggled).toEqual(['a']);
    expect(selected).toEqual([]);
  });

  it('oltre il limite blocca solo le cartelle non spuntate', () => {
    tree.checkedIds = new Set(['a']);
    tree.checkLimitReached = true;
    expect(tree.isCheckDisabled(entry('a'))).toBeFalse();
    expect(tree.isCheckDisabled(entry('b'))).toBeTrue();
    tree.toggleCheck(entry('b'));
    tree.toggleCheck(entry('a'));
    expect(toggled).toEqual(['a']);
  });

  it('un risultato della ricerca aggiunge la cartella, mai la toglie', async () => {
    const hit = {id: 'h', entityName: 'cartella', title: 'H', sinergiaFolder: true as const, path: [{id: 'h', entityName: 'cartella', title: 'H'}]};
    await tree.chooseHit(hit);
    tree.checkedIds = new Set(['h']);
    await tree.chooseHit(hit);
    expect(toggled).toEqual(['h']);
    expect(selected).toEqual([]);
  });
});
