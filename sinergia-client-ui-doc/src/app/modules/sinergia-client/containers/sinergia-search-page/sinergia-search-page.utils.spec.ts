import {DatePipe} from '@angular/common';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {buildFieldFilter, classifyField, ISearchField} from './sinergia-search-page.utils';

describe('sinergia-search-page utils', () => {
  const pipe = new DatePipe('it');
  const make = (kind: any, controls: {[k: string]: any}, extra: Partial<ISearchField> = {}): ISearchField => ({
    name: 'campo', kind, label: {it: 'Campo', en: 'Field'}, options: [], suggestions: [],
    refInput: new UntypedFormControl(''), datePattern: 'L', component: {},
    group: new UntypedFormGroup(Object.fromEntries(Object.entries(controls).map(([k, v]) => [k, new UntypedFormControl(v)]))),
    ...extra
  });
  let id = 0;
  const next = () => id++;

  it('classifica i tipi', () => {
    expect(classifyField({type: 'datetime', entityComponentWidget: {datePattern: 'L'}})).toBe('date');
    expect(classifyField({type: 'datetime', entityComponentWidget: {datePattern: 'L LT'}})).toBe('datetime');
    expect(classifyField({type: 'boolean'})).toBe('boolean');
    expect(classifyField({type: 'weakreference'})).toBe('ref');
    expect(classifyField({type: 'string', entityComponentWidget: {type: 'combobox'}})).toBe('list');
    expect(classifyField({type: 'long'})).toBe('number');
    expect(classifyField({type: 'string'})).toBe('text');
    expect(classifyField({type: 'asset', componentType: 'containedEntity'})).toBeNull();
  });

  it('campi vuoti non producono filtri', () => {
    expect(buildFieldFilter(make('text', {value: ''}), pipe, next)).toBeNull();
    expect(buildFieldFilter(make('boolean', {value: ''}), pipe, next)).toBeNull();
    expect(buildFieldFilter(make('ref', {value: []}), pipe, next)).toBeNull();
  });

  it('testo = contiene, booleano = true/false, riferimento = itemId', () => {
    expect(buildFieldFilter(make('text', {value: 'abc'}), pipe, next).operator).toBe('=*=');
    expect(buildFieldFilter(make('boolean', {value: 'false'}), pipe, next).rsqlSF).toBe(false);
    const ref = buildFieldFilter(make('ref', {value: [{itemId: 'a', repr: {it: 'A', en: 'A'}}]}), pipe, next);
    expect(ref.rsqlPF).toBe('campo.itemId');
    expect(ref.rsqlSF).toBe('a');
  });

  it('intervallo data include il giorno finale', () => {
    const f = buildFieldFilter(make('date', {from: '2026-01-01T00:00:00.000Z', to: '2026-01-31T00:00:00.000Z'}), pipe, next);
    expect(f[0].rsqlSF).toBe('2026-01-01');
    expect(f[2].operator).toBe('=lt=');
    expect(f[2].rsqlSF).toBe('2026-02-01');
  });
});
