import {SinergiaFolderContentsComponent} from './sinergia-folder-contents.component';
import {IFolderNode, TITLE_ONLY_TABLE} from '../../sinergia-folders.models';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

const node = (id: string, entityName: string, title: string, sinergiaFolder = false): IFolderNode =>
  ({id, entityName, title, sinergiaFolder});

describe('SinergiaFolderContentsComponent', () => {
  let component: SinergiaFolderContentsComponent;

  beforeEach(() => {
    component = new SinergiaFolderContentsComponent({getCurrentLanguage: () => 'it'} as SinergiaLocaleService);
  });

  it('separa sottocartelle e documenti, raggruppando i documenti per tipo', () => {
    component.typeLabels = {fattura: 'Fatture', nota: 'Note'};
    component.children = [
      node('1', 'pratica', 'B', true),
      node('2', 'pratica', 'A', true),
      node('3', 'nota', 'N1'),
      node('4', 'fattura', 'F2'),
      node('5', 'fattura', 'F1')
    ];
    component.ngOnChanges();
    expect(component.folders.map(f => f.title)).toEqual(['A', 'B']);
    expect(component.groups.map(g => g.label)).toEqual(['Fatture', 'Note']);
    expect(component.groups[0].items.map(i => i.title)).toEqual(['F1', 'F2']);
  });

  it('ignora i figli senza id e usa il nome entità se manca l\'etichetta', () => {
    component.children = [node('', 'x', 'senza id'), node('9', 'tipo_x', 'Doc')];
    component.ngOnChanges();
    expect(component.groups.length).toBe(1);
    expect(component.groups[0].label).toBe('tipo_x');
  });

  it('con children null non mostra nulla', () => {
    component.children = null;
    component.ngOnChanges();
    expect(component.folders).toEqual([]);
    expect(component.groups).toEqual([]);
  });

  it('«Togli» solo con permesso esplicito sul tipo', () => {
    const doc = node('3', 'nota', 'N');
    component.removableTypes = null;
    expect(component.canRemove(doc)).toBeFalse();
    component.removableTypes = ['fattura'];
    expect(component.canRemove(doc)).toBeFalse();
    component.removableTypes = ['nota'];
    expect(component.canRemove(doc)).toBeTrue();
  });

  it('i conteggi sono mostrati solo se numerici', () => {
    expect(component.count(0)).toBe(0);
    expect(component.count(null)).toBeNull();
    expect(component.count(undefined)).toBeNull();
  });

  it('sceglie la chiave per cartella o sottocartella', () => {
    component.isRoot = false;
    expect(component.ckey('k')).toBe('k.sub');
    component.isRoot = true;
    expect(component.ckey('k')).toBe('k.root');
    component.isRoot = null;
    expect(component.ckey('k')).toBe('k.root');
  });

  it('usa le colonne del tipo e i campi letti, con il solo titolo come ripiego', () => {
    const table = {
      tableConfig: {
        nome_file: {name: 'nome_file', labelMultilingual: {it: 'Nome File', en: 'File name'}, type: 'link', visible: '1'} as any,
        origine: {name: 'origine', labelMultilingual: {it: 'Origine', en: 'Origin'}, type: 'string', visible: '1'} as any
      },
      columns: ['nome_file', 'origine']
    };
    component.typeTables = {document: table};
    component.rows = {'3': {nome_file: 'a.pdf', origine: 'generato'}};
    const item = node('3', 'document', 'A');

    expect(component.tableOf('document')).toBe(table);
    expect(component.tableOf('altro')).toBe(TITLE_ONLY_TABLE);
    expect(component.columnLabel(table, 'origine')).toBe('Origine');
    expect(component.valueOf(item, 'origine')).toBe('generato');
    expect(component.valueOf(node('9', 'document', 'Senza campi'), 'title')).toBe('Senza campi');
  });

  it('pagina i documenti del gruppo a 10 righe e riporta la pagina valida', () => {
    component.children = Array.from({length: 21}, (_, n) => node(String(n + 1), 'document', 'D' + String(n + 1).padStart(2, '0')));
    component.ngOnChanges();
    const group = component.groups[0];

    expect(component.pagedItems(group).length).toBe(10);
    expect(component.rangeStart(group)).toBe(1);
    expect(component.rangeEnd(group)).toBe(10);
    component.goToPage(group, 2);
    expect(component.pagedItems(group).length).toBe(1);
    expect(component.hasNextPage(group)).toBeFalse();
    component.changePageSize(group, {target: {value: '20'}} as unknown as Event);
    expect(component.pageIndex(group)).toBe(0);
    expect(component.pagedItems(group).length).toBe(20);
    component.goToPage(group, 5);
    expect(component.pageIndex(group)).toBe(1);
  });
});
