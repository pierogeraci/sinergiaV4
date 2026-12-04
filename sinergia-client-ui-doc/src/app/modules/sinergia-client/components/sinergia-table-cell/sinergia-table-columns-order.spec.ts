import {buildEntityTableConfig, sortByTableConfigOrder} from './sinergia-table-columns';

const component = (name: string, order: any, extra: any = {}) => ({
  name,
  entityComponentTableConfig: {order, entityTableColumn: '1', ...extra}
}) as any;

describe('ordine colonne scelto in Admin', () => {
  it('mette prima le colonne elencate, poi le altre in ordine naturale', () => {
    const sorted = sortByTableConfigOrder([
      component('a', 103), component('b', 1), component('c', 104), component('d', 2)]);
    expect(sorted.map(c => c.name)).toEqual(['b', 'd', 'a', 'c']);
  });

  it('conserva l\'ordine del server se manca un ordine numerico', () => {
    const items = [component('a', 5), component('b', null), component('c', 1)];
    expect(sortByTableConfigOrder(items)).toBe(items);
  });

  it('è stabile a parità di ordine', () => {
    const sorted = sortByTableConfigOrder([component('a', 1), component('b', 1)]);
    expect(sorted.map(c => c.name)).toEqual(['a', 'b']);
  });

  it('la configurazione di tabella segue l\'ordine scelto', () => {
    const config = buildEntityTableConfig([component('a', 102), component('b', 1)]);
    expect(Object.keys(config)).toEqual(['b', 'a']);
  });
});
