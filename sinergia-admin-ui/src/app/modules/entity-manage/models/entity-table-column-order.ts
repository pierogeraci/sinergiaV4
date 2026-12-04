import type {IProperty} from './interfaces';

/**
 * Ordine delle colonne nelle liste del Client (`tableColumnOrder` dell'entità).
 *
 * Il server resta l'autorità: normalizza la lista sui campi ammessi e mette in coda, nell'ordine
 * naturale, le colonne non elencate. Qui si ricostruisce lo stesso elenco per il riquadro di
 * riordino: campi di primo livello mostrati come colonna, poi le colonne di audit. Il campo per
 * Apri e la colonna Cartelle hanno posizione fissa e non fanno parte dell'elenco.
 */
export interface ITableOrderColumn {
  name: string;
  labelIT: string;
  labelEN: string;
  audit: boolean;
  reference: boolean;
}

/** Colonna calcolata con posizione fissa, mai riordinabile. */
const FOLDERS_COLUMN = 'folders';

/**
 * Colonne riordinabili nell'ordine naturale (quello usato quando non c'è un ordine salvato).
 * Le colonne di audit sono sempre incluse, anche con il flag spento, così la posizione scelta
 * resta quando vengono riattivate.
 */
export function naturalTableOrderColumns(properties: IProperty[] | null | undefined,
                                         openPropertyName: string | null | undefined): ITableOrderColumn[] {
  const list = (properties ?? []).filter(p => !!p && !p.structuredId && !!p.propertyName);
  const toColumn = (p: IProperty, audit: boolean): ITableOrderColumn => ({
    name: p.propertyName,
    labelIT: p.labelIT,
    labelEN: p.labelEN,
    audit,
    reference: p.type?.toLowerCase() === 'weakreference'
  });
  const real = list
    .filter(p => !p.systemProperty && p.tableColumn && p.type?.toLowerCase() !== 'structured')
    .map(p => toColumn(p, false));
  const realNames = new Set(list.filter(p => !p.systemProperty).map(p => p.propertyName));
  const audit = list
    .filter(p => p.systemProperty && p.propertyName !== FOLDERS_COLUMN && !realNames.has(p.propertyName))
    .map(p => toColumn(p, true));
  const seen = new Set<string>();
  return [...real, ...audit].filter(c => {
    if (c.name === FOLDERS_COLUMN || c.name === openPropertyName || seen.has(c.name)) return false;
    seen.add(c.name);
    return true;
  });
}

/** Applica l'ordine salvato: prima i nomi elencati, poi gli altri nell'ordine naturale. */
export function applyTableColumnOrder(natural: ITableOrderColumn[],
                                      order: string[] | null | undefined): ITableOrderColumn[] {
  const byName = new Map(natural.map(c => [c.name, c]));
  const listed: ITableOrderColumn[] = [];
  for (const name of order ?? []) {
    const column = byName.get(name);
    if (column && !listed.includes(column)) listed.push(column);
  }
  return [...listed, ...natural.filter(c => !listed.includes(c))];
}

/**
 * Sposta una colonna visibile al posto di un'altra visibile, lasciando ferme quelle nascoste
 * (le colonne di audit quando il flag è spento).
 */
export function moveTableColumn(columns: ITableOrderColumn[], visible: ITableOrderColumn[],
                                from: number, to: number): ITableOrderColumn[] {
  if (from === to || from < 0 || to < 0 || from >= visible.length || to >= visible.length) return columns;
  const next = [...columns];
  const source = next.indexOf(visible[from]);
  const [item] = next.splice(source, 1);
  const target = next.indexOf(visible[to]);
  next.splice(to > from ? target + 1 : target, 0, item);
  return next;
}

/**
 * Valore da inviare al server: `null` conserva l'ordine salvato (nessuna modifica), `[]` torna
 * all'ordine naturale, altrimenti l'elenco completo dei nomi.
 */
export function serializeTableColumnOrder(columns: ITableOrderColumn[], natural: ITableOrderColumn[],
                                          changed: boolean): string[] | null {
  if (!changed) return null;
  const names = columns.map(c => c.name);
  return names.every((name, index) => natural[index]?.name === name) ? [] : names;
}
