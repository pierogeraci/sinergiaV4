/**
 * Griglia a 12 colonne dell'editor dei layout: funzioni pure, senza dipendenze da Angular.
 *
 * Tutte le operazioni lavorano sull'elenco COMPLETO dei campi di una sezione per un dispositivo
 * e restituiscono un nuovo elenco (mai mutazioni). Quando un'operazione non è possibile restituiscono
 * un errore esplicito: non esistono ripieghi silenziosi (es. «colonna 1» se non c'è spazio).
 */

export const GRID_COLUMNS = 12;
export const DEFAULT_FIELD_WIDTH = 6;

export interface GridField {
  row: number;
  startingCol: number;
  endingCol: number;
}

export type GridErrorCode = 'NOT_FOUND' | 'INVALID_SPAN' | 'OUT_OF_RANGE' | 'COLLISION' | 'NO_SPACE';

export interface GridResult<T extends GridField> {
  ok: boolean;
  fields: T[];
  error?: GridErrorCode;
}

export type GridIssueCode =
  | 'OUT_OF_RANGE' | 'INVALID_SPAN' | 'OVERLAP'
  | 'DUPLICATE_IN_SECTION' | 'FIELD_IN_MULTIPLE_SECTIONS' | 'EMPTY_SECTION' | 'EMPTY_ROW'
  /** Campo obbligatorio per un'azione ma non collocato: con un layout non compare nella form */
  | 'REQUIRED_NOT_PLACED';

export interface GridIssue {
  code: GridIssueCode;
  severity: 'error' | 'warning';
  section: number;
  device?: string;
  field?: string;
  row?: number;
  /** Per FIELD_IN_MULTIPLE_SECTIONS: tutte le sezioni che contengono il campo */
  sections?: number[];
}

export interface LayoutSectionLike {
  mobile?: any[];
  tablet?: any[];
  laptop?: any[];
  desktop?: any[];
}

export const LAYOUT_DEVICES = ['mobile', 'tablet', 'laptop', 'desktop'] as const;

const ok = <T extends GridField>(fields: T[]): GridResult<T> => ({ok: true, fields});
const fail = <T extends GridField>(fields: T[], error: GridErrorCode): GridResult<T> => ({ok: false, fields, error});

/** Larghezza inclusiva in colonne. */
export function widthOf(field: GridField): number {
  return field.endingCol - field.startingCol + 1;
}

/** Righe presenti, in ordine crescente e senza duplicati. */
export function getRows(fields: GridField[] | null | undefined): number[] {
  return Array.from(new Set((fields ?? []).map(f => f.row))).sort((a, b) => a - b);
}

/** Campi di una riga, ordinati per colonna iniziale. */
export function fieldsInRow<T extends GridField>(fields: T[] | null | undefined, row: number): T[] {
  return (fields ?? []).filter(f => f.row === row).sort((a, b) => a.startingCol - b.startingCol);
}

/** Prima colonna (1-based) di un segmento libero e contiguo di `width` colonne, oppure null. */
export function findFreeSegment(rowFields: GridField[], width: number): number | null {
  if (!Number.isInteger(width) || width < 1 || width > GRID_COLUMNS) {
    return null;
  }
  const occupied = new Array<boolean>(GRID_COLUMNS).fill(false);
  rowFields.forEach(f => {
    for (let c = Math.max(1, f.startingCol); c <= Math.min(GRID_COLUMNS, f.endingCol); c++) {
      occupied[c - 1] = true;
    }
  });
  for (let start = 0; start + width <= GRID_COLUMNS; start++) {
    if (occupied.slice(start, start + width).every(busy => !busy)) {
      return start + 1;
    }
  }
  return null;
}

/** Sostituisce il campo (per riferimento) con uno nuovo. */
function replace<T extends GridField>(fields: T[], oldField: T, newField: T): T[] {
  return fields.map(f => f === oldField ? newField : f);
}

/** Cambia colonna iniziale e finale di un campo, rifiutando limiti non validi e collisioni. */
export function setSpan<T extends GridField>(fields: T[], field: T, startingCol: number, endingCol: number): GridResult<T> {
  if (!fields.includes(field)) {
    return fail(fields, 'NOT_FOUND');
  }
  if (!Number.isInteger(startingCol) || !Number.isInteger(endingCol) || endingCol < startingCol) {
    return fail(fields, 'INVALID_SPAN');
  }
  if (startingCol < 1 || endingCol > GRID_COLUMNS) {
    return fail(fields, 'OUT_OF_RANGE');
  }
  const others = fields.filter(f => f !== field && f.row === field.row);
  if (others.some(o => o.startingCol <= endingCol && o.endingCol >= startingCol)) {
    return fail(fields, 'COLLISION');
  }
  return ok(replace(fields, field, {...field, startingCol, endingCol}));
}

/** Ridimensiona il campo spostandone la colonna finale. */
export function resizeField<T extends GridField>(fields: T[], field: T, newEndingCol: number): GridResult<T> {
  return setSpan(fields, field, field.startingCol, newEndingCol);
}

/**
 * Riordina un campo nella sua riga. Le larghezze sono conservate; margine iniziale e spazi fra i campi
 * restano quelli della riga originale, riapplicati nel nuovo ordine.
 */
export function moveWithinRow<T extends GridField>(fields: T[], field: T, newIndex: number): GridResult<T> {
  if (!fields.includes(field)) {
    return fail(fields, 'NOT_FOUND');
  }
  const original = fieldsInRow(fields, field.row);
  const order = original.filter(f => f !== field);
  order.splice(Math.max(0, Math.min(newIndex, order.length)), 0, field);

  const lead = original[0].startingCol - 1;
  const gaps = original.slice(1).map((f, i) => f.startingCol - original[i].endingCol - 1);
  let cursor = 1 + lead;
  const placed = new Map<T, T>();
  order.forEach((f, i) => {
    const width = widthOf(f);
    placed.set(f, {...f, startingCol: cursor, endingCol: cursor + width - 1});
    cursor += width + (gaps[i] ?? 0);
  });
  return ok(fields.map(f => placed.get(f) ?? f));
}

/**
 * Sposta un campo in un'altra riga (della stessa sezione), nel primo segmento libero contiguo.
 * Se la riga di destinazione non ha spazio restituisce NO_SPACE e lascia tutto invariato.
 */
export function moveToRow<T extends GridField>(fields: T[], field: T, targetRow: number, targetIndex?: number): GridResult<T> {
  if (!fields.includes(field)) {
    return fail(fields, 'NOT_FOUND');
  }
  if (targetRow === field.row) {
    return targetIndex === undefined ? ok(fields) : moveWithinRow(fields, field, targetIndex);
  }
  const others = fields.filter(f => f !== field);
  const width = widthOf(field);
  const start = findFreeSegment(fieldsInRow(others, targetRow), width);
  if (start === null) {
    return fail(fields, 'NO_SPACE');
  }
  const moved = {...field, row: targetRow, startingCol: start, endingCol: start + width - 1};
  const next = [...others, moved];
  return targetIndex === undefined ? ok(next) : moveWithinRow(next, moved, targetIndex);
}

/**
 * Colloca un campo (già nell'elenco) nella riga indicata, a partire dalla colonna richiesta, conservandone
 * la larghezza. Serve al rilascio del trascinamento: `anchorCol` è la colonna sotto il puntatore.
 * - la colonna sotto il puntatore è occupata da un altro campo: COLLISION (il chiamante decide, es. riordino);
 * - lo spazio libero che contiene quella colonna è più stretto del campo: NO_SPACE;
 * - altrimenti il campo parte da `startingCol`, spostato quanto basta per restare in quello spazio libero.
 * Le celle occupate dal campo stesso contano come libere. In caso di errore l'elenco resta invariato.
 */
export function placeAt<T extends GridField>(
  fields: T[], field: T, targetRow: number, startingCol: number, anchorCol: number
): GridResult<T> {
  if (!fields.includes(field)) {
    return fail(fields, 'NOT_FOUND');
  }
  if (![startingCol, anchorCol].every(Number.isFinite)) {
    return fail(fields, 'INVALID_SPAN');
  }
  const width = widthOf(field);
  const occupied = new Array<boolean>(GRID_COLUMNS).fill(false);
  fieldsInRow(fields.filter(f => f !== field), targetRow).forEach(f => {
    for (let c = Math.max(1, f.startingCol); c <= Math.min(GRID_COLUMNS, f.endingCol); c++) {
      occupied[c - 1] = true;
    }
  });
  const anchor = Math.min(GRID_COLUMNS, Math.max(1, Math.round(anchorCol)));
  if (occupied[anchor - 1]) {
    return fail(fields, 'COLLISION');
  }
  let gapStart = anchor;
  while (gapStart > 1 && !occupied[gapStart - 2]) {
    gapStart--;
  }
  let gapEnd = anchor;
  while (gapEnd < GRID_COLUMNS && !occupied[gapEnd]) {
    gapEnd++;
  }
  if (gapEnd - gapStart + 1 < width) {
    return fail(fields, 'NO_SPACE');
  }
  const start = Math.min(gapEnd - width + 1, Math.max(gapStart, Math.round(startingCol)));
  return ok(replace(fields, field, {...field, row: targetRow, startingCol: start, endingCol: start + width - 1}));
}

/**
 * Mette il campo (già nell'elenco) da solo in una riga nuova inserita prima di `beforeRow`: le righe da
 * `beforeRow` in poi scendono di una. Larghezza conservata, colonna iniziale `startingCol` riportata nella
 * griglia. Una riga nuova è sempre libera: l'unico errore è un campo che non appartiene all'elenco.
 * Le righe rimaste vuote (es. quella da cui il campo è partito) vanno compattate con normalizeRows.
 */
export function insertRowAt<T extends GridField>(fields: T[], field: T, beforeRow: number, startingCol: number): GridResult<T> {
  if (!fields.includes(field)) {
    return fail(fields, 'NOT_FOUND');
  }
  if (!Number.isFinite(startingCol) || !Number.isInteger(beforeRow)) {
    return fail(fields, 'INVALID_SPAN');
  }
  const width = widthOf(field);
  const start = Math.min(GRID_COLUMNS - width + 1, Math.max(1, Math.round(startingCol)));
  return ok(fields.map(f => f === field
    ? {...f, row: beforeRow, startingCol: start, endingCol: start + width - 1}
    : f.row >= beforeRow ? {...f, row: f.row + 1} : f));
}

/** Riga successiva all'ultima in uso (0 se vuota). */
export function nextRow(fields: GridField[] | null | undefined): number {
  const rows = getRows(fields);
  return rows.length === 0 ? 0 : rows[rows.length - 1] + 1;
}

/** Inserisce un nuovo campo nella riga indicata o in una riga nuova. */
export function insertField<T extends GridField>(
  fields: T[], base: Omit<T, keyof GridField>, targetRow: number | 'new', width = DEFAULT_FIELD_WIDTH
): GridResult<T> {
  const row = targetRow === 'new' ? nextRow(fields) : targetRow;
  const start = findFreeSegment(fieldsInRow(fields, row), width);
  if (start === null) {
    return fail(fields, 'NO_SPACE');
  }
  const created = {...base, row, startingCol: start, endingCol: start + width - 1} as T;
  return ok([...fields, created]);
}

export function removeField<T extends GridField>(fields: T[], field: T): GridResult<T> {
  return fields.includes(field) ? ok(fields.filter(f => f !== field)) : fail(fields, 'NOT_FOUND');
}

/** Compatta i numeri di riga in 0..n-1 mantenendo l'ordine; l'elenco è ordinato per riga e colonna. */
export function normalizeRows<T extends GridField>(fields: T[] | null | undefined): T[] {
  const rows = getRows(fields);
  return (fields ?? [])
    .map(f => ({...f, row: rows.indexOf(f.row)}))
    .sort((a, b) => a.row - b.row || a.startingCol - b.startingCol);
}

/**
 * Classi Bootstrap 5 di un campo. L'offset è relativo alla fine del campo precedente della riga.
 * Senza breakpoint le classi sono quelle senza prefisso (l'editor mostra un dispositivo alla volta);
 * `col-xs-*` non esiste in Bootstrap 5, `xs` produce quindi `col-N` e `offset-N`.
 */
export function columnClasses(rowFields: GridField[], index: number, breakpoint?: string): string[] {
  const field = rowFields[index];
  const infix = !breakpoint || breakpoint === 'xs' ? '' : `-${breakpoint}`;
  const previousEnd = index === 0 ? 0 : rowFields[index - 1].endingCol;
  const offset = Math.max(0, field.startingCol - 1 - previousEnd);
  return [`col${infix}-${widthOf(field)}`, ...(offset > 0 ? [`offset${infix}-${offset}`] : [])];
}

/** Problemi geometrici di un elenco di campi (limiti, intervallo, sovrapposizioni). */
export function validateSpans(fields: GridField[] | null | undefined): Pick<GridIssue, 'code' | 'row' | 'field'>[] {
  const issues: Pick<GridIssue, 'code' | 'row' | 'field'>[] = [];
  for (const row of getRows(fields)) {
    const inRow = fieldsInRow(fields, row);
    inRow.forEach((f, i) => {
      const field = fieldKey(f);
      if (f.endingCol < f.startingCol) {
        issues.push({code: 'INVALID_SPAN', row, field});
      } else if (f.startingCol < 1 || f.endingCol > GRID_COLUMNS) {
        issues.push({code: 'OUT_OF_RANGE', row, field});
      }
      if (i > 0 && inRow[i - 1].endingCol >= f.startingCol) {
        issues.push({code: 'OVERLAP', row, field});
      }
    });
  }
  return issues;
}

/** Vero se i numeri di riga non sono 0..n-1 (righe vuote prima o fra le righe occupate). */
export function hasEmptyRows(fields: GridField[] | null | undefined): boolean {
  return getRows(fields).some((row, i) => row !== i);
}

function fieldKey(f: any): string {
  return f?.componentId ?? f?.componentName ?? '';
}

/**
 * Validazione dell'intero layout (regole approvate):
 * - un campo non compare due volte nella stessa sezione/dispositivo;
 * - un campo appartiene a una sola sezione (anche su dispositivi diversi);
 * - una sezione senza campi non è supportata (avviso);
 * - righe vuote non sono supportate (avviso: il salvataggio le compatta);
 * - geometria valida su ogni dispositivo.
 */
export function validateLayout(sections: LayoutSectionLike[]): GridIssue[] {
  const issues: GridIssue[] = [];
  const sectionsOfField = new Map<string, Set<number>>();

  sections.forEach((section, si) => {
    let total = 0;
    for (const device of LAYOUT_DEVICES) {
      const fields = (section[device] ?? []) as any[];
      total += fields.length;
      const seen = new Set<string>();
      fields.forEach(f => {
        const key = fieldKey(f);
        if (seen.has(key)) {
          issues.push({code: 'DUPLICATE_IN_SECTION', severity: 'error', section: si, device, field: key});
        }
        seen.add(key);
        if (!sectionsOfField.has(key)) {
          sectionsOfField.set(key, new Set());
        }
        sectionsOfField.get(key)!.add(si);
      });
      validateSpans(fields).forEach(i => issues.push({...i, severity: 'error', section: si, device}));
      if (hasEmptyRows(fields)) {
        issues.push({code: 'EMPTY_ROW', severity: 'warning', section: si, device});
      }
    }
    if (total === 0) {
      issues.push({code: 'EMPTY_SECTION', severity: 'warning', section: si});
    }
  });

  sectionsOfField.forEach((set, key) => {
    if (set.size > 1) {
      const all = [...set].sort((a, b) => a - b);
      issues.push({code: 'FIELD_IN_MULTIPLE_SECTIONS', severity: 'error', section: all[0], field: key, sections: all});
    }
  });
  return issues;
}
