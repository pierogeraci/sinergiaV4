import {DatePipe, registerLocaleData} from '@angular/common';
import localeIt from '@angular/common/locales/it';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {buildFieldFilter, buildReferenceCriteria, classifyField, ISearchField} from './sinergia-search-page.utils';

describe('sinergia-search-page utils', () => {
  registerLocaleData(localeIt, 'it'); // eseguite da sole, queste spec non passano dal bootstrap dell'app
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

  it('criteri di referenza: formato del motore, solo campi valorizzati', () => {
    const fields = [
      make('text', {value: ' rossi '}, {name: 'cognome'}),
      make('text', {value: ''}, {name: 'vuoto'}),
      make('number', {value: 5}, {name: 'eta'}),
      make('boolean', {value: 'false'}, {name: 'attivo'}),
      make('ref', {value: [{itemId: 'a'.repeat(24), repr: {it: 'A', en: 'A'}}]}, {name: 'sede'}),
      make('ref', {value: [{itemId: 'a'.repeat(24), repr: {}}, {itemId: 'b'.repeat(24), repr: {}}]}, {name: 'sedi'}),
      make('date', {from: '2026-01-10T00:00:00.000Z', to: '2026-01-12T00:00:00.000Z'}, {name: 'nascita'})
    ];
    const {criteria, labels} = buildReferenceCriteria(fields, pipe);
    expect(criteria.slice(0, 5)).toEqual([
      {fieldName: 'data.cognome', operationType: 'CONTAINS', value: 'rossi'},
      {fieldName: 'data.eta', operationType: 'EQ', value: 5},
      {fieldName: 'data.attivo', operationType: 'EQ', value: false},
      {fieldName: 'data.sede.itemId', operationType: 'EQ', value: 'a'.repeat(24)},
      {fieldName: 'data.sedi.itemId', operationType: 'IN', value: ['a'.repeat(24), 'b'.repeat(24)]}
    ]);
    expect(criteria.slice(5).map(c => [c.fieldName, c.operationType])).toEqual([
      ['data.nascita', 'GTE'], ['data.nascita', 'LT']
    ]);
    expect(criteria.every(c => typeof c.value !== 'object' || Array.isArray(c.value))).toBeTrue();
    expect(labels.length).toBe(criteria.length);
  });

  it('criteri di referenza: nessun campo valorizzato = elenco vuoto', () => {
    expect(buildReferenceCriteria([make('text', {value: ''}), make('ref', {value: []})], pipe))
      .toEqual({criteria: [], labels: []});
    expect(buildReferenceCriteria([], pipe).criteria).toEqual([]);
  });
});
