import {lookupSearchFilters} from './lookup-search-filters.util';

describe('advanced lookup expressions', () => {
  const leaf = (name: string, value: any = true) => ({type: 'custom', rsqlPF: name, operator: '==', rsqlSF: value});
  const system = (name: string, value: any) => ({type: 'system', rsqlPF: name, rsqlSF: value});

  it('keeps nested AND/OR groups and literal JSON values', () => {
    const expression = [[leaf('a', 5), 'OR', leaf('b', '5')], 'AND', leaf('c', false)];
    expect(lookupSearchFilters(expression, () => null)).toEqual(expression);
  });

  it('removes browser-owned scope and separates mandatory title text', () => {
    const expression = [[leaf('entity', 'forbidden')], 'AND',
      [system('item', '0')], 'AND',
      [[leaf('a'), 'OR', leaf('b')]], 'AND',
      [{type: 'generalEntity', rsqlPF: 'generalEntity', rsqlSF: 'Project'}]];
    expect(lookupSearchFilters(expression, () => null)).toEqual([[[leaf('a'), 'OR', leaf('b')]]]);
  });

  it('preserves typed filters, array inequality and nested system date ranges', () => {
    const typed = {fieldName: 'data.enabled', operationType: 'EQ', value: true};
    const neq = {...leaf('status', ['closed', 'deleted']), operator: '!='};
    const dates = [
      {fieldName: 'creationDate', operationType: 'GTE', value: '2026-01-01'},
      {fieldName: 'creationDate', operationType: 'LTE', value: '2026-01-31'}
    ];
    expect(lookupSearchFilters([typed, 'OR', [neq, 'AND', system('creationDate', 'TODAY')]],
      () => dates)).toEqual([typed, 'OR', [neq, 'AND', dates]]);
  });

  it('allows empty root and ignores disabled date selectors', () => {
    expect(lookupSearchFilters([], () => null)).toEqual([]);
    expect(lookupSearchFilters([system('creationDate', 'ANY')], () => null)).toEqual([]);
  });

  it('does not silently drop unsupported system restrictions', () => {
    expect(() => lookupSearchFilters([system('unknown', 'x')], () => null)).toThrow();
    expect(() => lookupSearchFilters([leaf('a'), 'XOR', leaf('b')], () => null)).toThrow();
    expect(() => lookupSearchFilters(null, () => null)).toThrow();
  });
});
