import {
  applyTableColumnOrder,
  moveTableColumn,
  naturalTableOrderColumns,
  serializeTableColumnOrder
} from './entity-table-column-order';

const prop = (propertyName: string, extra: any = {}) => ({
  propertyName, labelIT: propertyName, labelEN: propertyName, type: 'STRING', tableColumn: true, ...extra
}) as any;

const properties = [
  prop('title'), prop('code'), prop('hiddenField', {tableColumn: false}), prop('client', {type: 'WEAKREFERENCE'}),
  prop('child', {structuredId: 's1'}),
  prop('creationDate', {systemProperty: true, tableColumn: false}),
  prop('creationUser', {systemProperty: true, tableColumn: false}),
  prop('folders', {systemProperty: true})
];

describe('ordine colonne delle liste', () => {
  it('elenca i campi colonna e le colonne di audit, senza Apri, Cartelle e figli', () => {
    const names = naturalTableOrderColumns(properties, 'title').map(c => c.name);
    expect(names).toEqual(['code', 'client', 'creationDate', 'creationUser']);
  });

  it('applica l\'ordine salvato e mette in coda le colonne non elencate', () => {
    const natural = naturalTableOrderColumns(properties, 'title');
    const names = applyTableColumnOrder(natural, ['creationUser', 'unknown', 'client']).map(c => c.name);
    expect(names).toEqual(['creationUser', 'client', 'code', 'creationDate']);
  });

  it('sposta tra le colonne visibili lasciando ferme quelle nascoste', () => {
    const natural = naturalTableOrderColumns(properties, 'title');
    const ordered = applyTableColumnOrder(natural, ['code', 'creationDate', 'client', 'creationUser']);
    const visible = ordered.filter(c => !c.audit);
    const moved = moveTableColumn(ordered, visible, 1, 0).map(c => c.name);
    expect(moved).toEqual(['client', 'code', 'creationDate', 'creationUser']);
  });

  it('serializza null senza modifiche, [] se torna naturale, altrimenti la lista', () => {
    const natural = naturalTableOrderColumns(properties, 'title');
    const custom = applyTableColumnOrder(natural, ['client']);
    expect(serializeTableColumnOrder(custom, natural, false)).toBeNull();
    expect(serializeTableColumnOrder(natural, natural, true)).toEqual([]);
    expect(serializeTableColumnOrder(custom, natural, true)).toEqual(['client', 'code', 'creationDate', 'creationUser']);
  });
});
