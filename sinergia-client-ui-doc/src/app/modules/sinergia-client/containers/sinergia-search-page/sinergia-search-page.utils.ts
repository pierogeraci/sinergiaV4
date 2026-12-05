import {DatePipe} from '@angular/common';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {IMultilingual} from '../../../../models';
import {LOCALE_DATE_FORMATS} from '../../../../config/config';
import {COND_SEARCH_MULTILINGUAL} from '../../config/config';

export type FieldKind = 'text' | 'number' | 'date' | 'datetime' | 'list' | 'ref' | 'boolean';

/** Campo ricercabile dell'entità selezionata, con il suo gruppo di controlli. */
export interface ISearchField {
  name: string;
  kind: FieldKind;
  label: IMultilingual;
  group: UntypedFormGroup;
  options: any[];       // liste statiche: {key, value: {it, en}}
  suggestions: any[];   // riferimenti: {itemId, repr: {it, en}, ...}
  refInput: UntypedFormControl;
  datePattern: string;
  dateSettings?: {[bound: string]: any};
  component: any;
  /** Entità (o tipo di cartella) a cui appartiene il campo. */
  entityName?: string;
}

const TIME_PATTERN = /LT|LTS|[Hhms]/;

/** Tipo di controllo di ricerca per un campo; null se il campo non è ricercabile con un controllo semplice. */
export function classifyField(component: any): FieldKind | null {
  const type = (component.type ?? '').toString().toLowerCase();
  const widget = (component.entityComponentWidget?.type ?? '').toString();
  if (component.componentType === 'containedEntity' || ['asset', 'structure'].includes(type) || widget === 'password') {
    return null;
  }
  if (type === 'datetime') {
    return TIME_PATTERN.test(component.entityComponentWidget?.datePattern ?? 'L') ? 'datetime' : 'date';
  }
  if (type === 'boolean') {
    return 'boolean';
  }
  if (type === 'weakreference') {
    return 'ref';
  }
  if (['combobox', 'autocomplete'].includes(widget) || component.entityComponentFormConfig?.valuesFromList === '1') {
    return 'list';
  }
  if (type === 'long' || type === 'double') {
    return 'number';
  }
  return 'text';
}

const isEmpty = (value: any): boolean =>
  value === null || value === undefined || value === '' || (Array.isArray(value) && value.length === 0);

/**
 * Costruisce il filtro (contratto `custom` già usato dal pannello Filtri) per un campo, o null se il campo
 * non è valorizzato. I campi obbligatori in editing non lo sono nella ricerca.
 */
export function buildFieldFilter(field: ISearchField, datePipe: DatePipe, nextId: () => number): any | null {
  const labelOf = (operator: string, value: IMultilingual): IMultilingual => ({
    it: field.label.it + COND_SEARCH_MULTILINGUAL[operator].it + value.it,
    en: field.label.en + COND_SEARCH_MULTILINGUAL[operator].en + value.en
  });
  const make = (rsqlPF: string, operator: string, rsqlSF: any, valueLabel: IMultilingual) => ({
    id: nextId(), type: 'custom', rsqlPF, operator, rsqlSF, labelDataMultilingual: labelOf(operator, valueLabel)
  });
  const raw = field.group.getRawValue();

  switch (field.kind) {
    case 'text': {
      const text = (raw.value ?? '').toString().trim();
      return text ? make(field.name, '=*=', text, {it: text, en: text}) : null;
    }
    case 'number': {
      if (isEmpty(raw.value) || isNaN(Number(raw.value))) {
        return null;
      }
      return make(field.name, '==', Number(raw.value), {it: String(raw.value), en: String(raw.value)});
    }
    case 'list': {
      if (isEmpty(raw.value)) {
        return null;
      }
      const option = field.options.find(o => o.key === raw.value);
      return make(field.name, '==', raw.value, option?.value ?? {it: String(raw.value), en: String(raw.value)});
    }
    case 'boolean': {
      if (raw.value === '' || raw.value === null) {
        return null;
      }
      const yes = raw.value === 'true';
      return make(field.name, '==', yes, yes ? {it: 'Sì', en: 'Yes'} : {it: 'No', en: 'No'});
    }
    case 'ref': {
      const items: any[] = raw.value ?? [];
      if (items.length === 0) {
        return null;
      }
      const ids = items.map(item => item.itemId);
      const text = (lang: string) => items.map(item => item.repr?.[lang] ?? '').join(', ');
      return make(field.name + '.itemId', '==', ids.length === 1 ? ids[0] : ids, {it: text('it'), en: text('en')});
    }
    case 'date':
    case 'datetime': {
      const parts: any[] = [];
      const dateOnly = field.kind === 'date';
      if (raw.from) {
        const value = dateOnly ? datePipe.transform(raw.from, LOCALE_DATE_FORMATS.uts, 'UTC') : raw.from;
        parts.push(make(field.name, '=ge=', value, format(raw.from, field.kind, datePipe)));
      }
      if (raw.to) {
        if (dateOnly) {
          // il giorno finale è incluso: minore del giorno successivo
          const next = new Date(raw.to);
          next.setUTCDate(next.getUTCDate() + 1);
          parts.push(make(field.name, '=lt=', datePipe.transform(next, LOCALE_DATE_FORMATS.uts, 'UTC'), format(raw.to, field.kind, datePipe)));
        } else {
          parts.push(make(field.name, '=le=', raw.to, format(raw.to, field.kind, datePipe)));
        }
      }
      if (parts.length === 0) {
        return null;
      }
      return parts.length === 1 ? parts[0] : [parts[0], 'AND', parts[1]];
    }
  }
  return null;
}

function format(value: any, kind: FieldKind, datePipe: DatePipe): IMultilingual {
  const pattern = kind === 'date' ? 'dd/MM/yyyy' : 'dd/MM/yyyy HH:mm';
  const text = datePipe.transform(value, pattern, 'UTC') ?? '';
  return {it: text, en: text};
}

/** Criterio sulla destinazione della ricerca per referenza, nel formato del motore. */
export interface IReferenceCriterion {
  fieldName: string;
  operationType: string;
  value: any;
}

const REFERENCE_OPERATIONS: {[rsql: string]: string} = {
  '==': 'EQ', '=*=': 'CONTAINS', '=ge=': 'GTE', '=gt=': 'GT', '=le=': 'LTE', '=lt=': 'LT'
};

/**
 * Criteri (sempre in AND) sui campi valorizzati dell'entità destinazione. Nessun campo valorizzato =
 * elenco vuoto, cioè «qualsiasi istanza visibile»: la ricerca per referenza non richiede criteri.
 */
export function buildReferenceCriteria(fields: ISearchField[], datePipe: DatePipe): {criteria: IReferenceCriterion[], labels: IMultilingual[]} {
  const criteria: IReferenceCriterion[] = [];
  const labels: IMultilingual[] = [];
  let id = 0;
  for (const field of fields) {
    const built = buildFieldFilter(field, datePipe, () => id++);
    const parts: any[] = !built ? [] : (Array.isArray(built) ? built.filter(part => typeof part === 'object') : [built]);
    for (const part of parts) {
      const operationType = Array.isArray(part.rsqlSF) ? 'IN' : REFERENCE_OPERATIONS[part.operator];
      if (!operationType) {
        throw new Error('Unsupported reference criterion operator');
      }
      const value = part.rsqlSF instanceof Date ? part.rsqlSF.toISOString() : part.rsqlSF;
      criteria.push({fieldName: 'data.' + part.rsqlPF, operationType, value});
      labels.push(part.labelDataMultilingual);
    }
  }
  return {criteria, labels};
}
