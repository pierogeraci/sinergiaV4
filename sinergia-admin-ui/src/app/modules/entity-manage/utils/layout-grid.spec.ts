import {
  columnClasses, fieldsInRow, findFreeSegment, GridField, insertField, insertRowAt, moveToRow, moveWithinRow,
  normalizeRows, placeAt, removeField, resizeField, setSpan, validateLayout, validateSpans
} from './layout-grid';

interface F extends GridField { componentId: string; }
const f = (componentId: string, row: number, startingCol: number, endingCol: number): F =>
  ({componentId, row, startingCol, endingCol});
const byId = (fields: F[], id: string): F => fields.find(x => x.componentId === id)!;

describe('layout-grid', () => {

  describe('findFreeSegment', () => {
    it('ritorna la prima colonna libera contigua', () => {
      expect(findFreeSegment([f('a', 0, 1, 4)], 6)).toBe(5);
    });
    it('ritorna null se lo spazio libero non è contiguo anche se il totale basta', () => {
      // occupate 1-4 e 7-12 -> libere 5-6 (2 colonne), richieste 6
      expect(findFreeSegment([f('a', 0, 1, 4), f('b', 0, 7, 12)], 6)).toBeNull();
    });
    it('rifiuta larghezze non valide', () => {
      expect(findFreeSegment([], 0)).toBeNull();
      expect(findFreeSegment([], 13)).toBeNull();
    });
  });

  describe('resizeField / setSpan', () => {
    it('ridimensiona entro i limiti', () => {
      const a = f('a', 0, 1, 3);
      const r = resizeField([a], a, 6);
      expect(r.ok).toBeTrue();
      expect(r.fields[0].endingCol).toBe(6);
    });
    it('rifiuta oltre 12', () => {
      const a = f('a', 0, 1, 3);
      expect(resizeField([a], a, 13).error).toBe('OUT_OF_RANGE');
    });
    it('rifiuta sotto la colonna iniziale', () => {
      const a = f('a', 0, 4, 6);
      expect(resizeField([a], a, 3).error).toBe('INVALID_SPAN');
    });
    it('rifiuta la collisione con il campo successivo e lascia l\'elenco invariato', () => {
      const a = f('a', 0, 1, 3);
      const b = f('b', 0, 5, 8);
      const fields = [a, b];
      const r = resizeField(fields, a, 5);
      expect(r.error).toBe('COLLISION');
      expect(r.fields).toBe(fields);
    });
    it('ignora i campi di altre righe', () => {
      const a = f('a', 0, 1, 3);
      const b = f('b', 1, 1, 12);
      expect(resizeField([a, b], a, 12).ok).toBeTrue();
    });
    it('rifiuta un campo che non appartiene all\'elenco', () => {
      expect(setSpan([], f('a', 0, 1, 3), 1, 4).error).toBe('NOT_FOUND');
    });
  });

  describe('moveWithinRow', () => {
    it('riordina nella riga e conserva i campi delle altre righe', () => {
      const a = f('a', 0, 1, 3);
      const b = f('b', 0, 4, 9);
      const c = f('c', 1, 1, 12);
      const r = moveWithinRow([a, b, c], a, 1);
      expect(r.fields.length).toBe(3);
      expect(byId(r.fields, 'c')).toEqual(c);
      expect(fieldsInRow(r.fields, 0).map(x => x.componentId)).toEqual(['b', 'a']);
      expect(byId(r.fields, 'b')).toEqual(f('b', 0, 1, 6));
      expect(byId(r.fields, 'a')).toEqual(f('a', 0, 7, 9));
    });
    it('conserva margine iniziale e spazi fra i campi', () => {
      const a = f('a', 0, 2, 3);   // margine 1
      const b = f('b', 0, 6, 9);   // spazio 2
      const r = moveWithinRow([a, b], a, 1);
      expect(byId(r.fields, 'b')).toEqual(f('b', 0, 2, 5));
      expect(byId(r.fields, 'a')).toEqual(f('a', 0, 8, 9));
    });
    it('non produce sovrapposizioni né esce dalla griglia', () => {
      const a = f('a', 0, 1, 4);
      const b = f('b', 0, 5, 12);
      const r = moveWithinRow([a, b], b, 0);
      expect(validateSpans(r.fields)).toEqual([]);
    });
  });

  describe('moveToRow', () => {
    it('sposta in un\'altra riga nel segmento libero e aggiorna la sorgente', () => {
      const a = f('a', 0, 1, 6);
      const b = f('b', 0, 7, 12);
      const c = f('c', 1, 1, 6);
      const r = moveToRow([a, b, c], b, 1);
      expect(r.ok).toBeTrue();
      expect(fieldsInRow(r.fields, 0).map(x => x.componentId)).toEqual(['a']);
      expect(byId(r.fields, 'b')).toEqual(f('b', 1, 7, 12));
    });
    it('NO_SPACE se la riga di destinazione è piena o frammentata', () => {
      const a = f('a', 0, 1, 6);
      const c = f('c', 1, 1, 4);
      const d = f('d', 1, 7, 12);
      const fields = [a, c, d];
      const r = moveToRow(fields, a, 1);
      expect(r.error).toBe('NO_SPACE');
      expect(r.fields).toBe(fields);
    });
    it('verso una riga vuota non esistente usa le colonne di partenza libere', () => {
      const a = f('a', 0, 3, 8);
      const r = moveToRow([a], a, 5);
      expect(byId(r.fields, 'a')).toEqual(f('a', 5, 1, 6));
    });
    it('nella stessa riga con indice equivale a moveWithinRow', () => {
      const a = f('a', 0, 1, 6);
      const b = f('b', 0, 7, 12);
      const r = moveToRow([a, b], a, 0, 1);
      expect(fieldsInRow(r.fields, 0).map(x => x.componentId)).toEqual(['b', 'a']);
    });
  });

  describe('insertRowAt', () => {
    it('porta in alto un campo in una riga nuova e fa scendere le successive', () => {
      const a = f('a', 0, 1, 6);
      const b = f('b', 0, 7, 12);
      const c = f('c', 1, 1, 12);
      const d = f('d', 2, 7, 12);
      const r = insertRowAt([a, b, c, d], d, 0, 7);
      expect(r.ok).toBeTrue();
      const n = normalizeRows(r.fields);
      expect(byId(n, 'd')).toEqual(f('d', 0, 7, 12));
      expect(byId(n, 'a')).toEqual(f('a', 1, 1, 6));
      expect(byId(n, 'b')).toEqual(f('b', 1, 7, 12));
      expect(byId(n, 'c')).toEqual(f('c', 2, 1, 12));
      expect(validateLayout([{laptop: n}]).filter(i => i.severity === 'error')).toEqual([]);
    });
    it('fra due righe; la riga di partenza rimasta vuota viene compattata', () => {
      const a = f('a', 0, 1, 12);
      const b = f('b', 1, 1, 12);
      const c = f('c', 2, 1, 6);
      const n = normalizeRows(insertRowAt([a, b, c], c, 1, 1).fields);
      expect(n.map(x => [x.componentId, x.row])).toEqual([['a', 0], ['c', 1], ['b', 2]]);
    });
    it('verso il basso: il campo lascia la sua riga e la riga sotto resta dopo', () => {
      const a = f('a', 0, 1, 6);
      const b = f('b', 0, 7, 12);
      const c = f('c', 1, 1, 12);
      const n = normalizeRows(insertRowAt([a, b, c], a, 1, 1).fields);
      expect(n.map(x => [x.componentId, x.row])).toEqual([['b', 0], ['a', 1], ['c', 2]]);
    });
    it('riporta la colonna iniziale dentro la griglia', () => {
      const a = f('a', 0, 1, 6);
      expect(byId(insertRowAt([a], a, 0, 11).fields, 'a')).toEqual(f('a', 0, 7, 12));
      expect(byId(insertRowAt([a], a, 0, -3).fields, 'a')).toEqual(f('a', 0, 1, 6));
    });
    it('rifiuta un campo che non appartiene all\'elenco', () => {
      expect(insertRowAt([], f('a', 0, 1, 6), 0, 1).error).toBe('NOT_FOUND');
    });
  });

  describe('placeAt', () => {
    it('campo da solo a sinistra rilasciato a destra nella stessa riga', () => {
      const a = f('a', 0, 1, 6);
      const r = placeAt([a], a, 0, 7, 9);
      expect(r.ok).toBeTrue();
      expect(byId(r.fields, 'a')).toEqual(f('a', 0, 7, 12));
    });
    it('oltre il bordo destro resta dentro la griglia', () => {
      const a = f('a', 0, 1, 6);
      const r = placeAt([a], a, 0, 10, 11);
      expect(byId(r.fields, 'a')).toEqual(f('a', 0, 7, 12));
    });
    it('le celle del campo stesso contano come libere (spostamento di una colonna)', () => {
      const a = f('a', 0, 1, 6);
      const r = placeAt([a], a, 0, 2, 3);
      expect(byId(r.fields, 'a')).toEqual(f('a', 0, 2, 7));
    });
    it('in un\'altra riga usa la colonna del rilascio, non il primo spazio libero', () => {
      const a = f('a', 0, 1, 4);
      const b = f('b', 1, 1, 4);
      const r = placeAt([a, b], a, 1, 9, 10);
      expect(byId(r.fields, 'a')).toEqual(f('a', 1, 9, 12));
      expect(byId(r.fields, 'b')).toEqual(b);
    });
    it('si adatta allo spazio libero che contiene il puntatore', () => {
      const a = f('a', 0, 1, 4);
      const b = f('b', 1, 1, 4);
      const c = f('c', 1, 11, 12);
      // spazio libero 5-10: il campo largo 4 richiesto da 8 si ferma a 7-10
      const r = placeAt([a, b, c], a, 1, 8, 9);
      expect(byId(r.fields, 'a')).toEqual(f('a', 1, 7, 10));
    });
    it('COLLISION se il puntatore è sopra un altro campo', () => {
      const a = f('a', 0, 1, 6);
      const b = f('b', 0, 7, 12);
      const fields = [a, b];
      const r = placeAt(fields, a, 0, 7, 8);
      expect(r.error).toBe('COLLISION');
      expect(r.fields).toBe(fields);
    });
    it('NO_SPACE se lo spazio libero sotto il puntatore è più stretto del campo', () => {
      const a = f('a', 0, 1, 6);
      const b = f('b', 1, 1, 4);
      const c = f('c', 1, 9, 12);
      const fields = [a, b, c];
      const r = placeAt(fields, a, 1, 5, 6);
      expect(r.error).toBe('NO_SPACE');
      expect(r.fields).toBe(fields);
    });
    it('rifiuta un campo che non appartiene all\'elenco', () => {
      expect(placeAt([], f('a', 0, 1, 6), 0, 1, 1).error).toBe('NOT_FOUND');
    });
  });

  describe('insertField / removeField', () => {
    it('inserisce nella riga di destinazione, non in una calcolata dalla lunghezza', () => {
      const a = f('a', 0, 1, 6);
      const b = f('b', 1, 1, 12);
      const r = insertField<F>([a, b], {componentId: 'n'}, 0);
      expect(r.ok).toBeTrue();
      expect(byId(r.fields, 'n')).toEqual(f('n', 0, 7, 12));
    });
    it('«new» crea una riga dopo l\'ultima', () => {
      const r = insertField<F>([f('a', 3, 1, 6)], {componentId: 'n'}, 'new');
      expect(byId(r.fields, 'n').row).toBe(4);
    });
    it('«new» su elenco vuoto usa la riga 0', () => {
      expect(insertField<F>([], {componentId: 'n'}, 'new').fields[0].row).toBe(0);
    });
    it('NO_SPACE se la riga non ha segmento contiguo sufficiente', () => {
      const r = insertField<F>([f('a', 0, 1, 8)], {componentId: 'n'}, 0);
      expect(r.error).toBe('NO_SPACE');
      expect(r.fields.length).toBe(1);
    });
    it('rimuove per riferimento', () => {
      const a = f('a', 0, 1, 6);
      const b = f('b', 0, 7, 12);
      expect(removeField([a, b], a).fields).toEqual([b]);
      expect(removeField([a], b).error).toBe('NOT_FOUND');
    });
  });

  describe('normalizeRows', () => {
    it('compatta righe 0, 3, 7 in 0, 1, 2', () => {
      const r = normalizeRows([f('c', 7, 1, 6), f('a', 0, 1, 6), f('b', 3, 1, 6)]);
      expect(r.map(x => [x.componentId, x.row])).toEqual([['a', 0], ['b', 1], ['c', 2]]);
    });
    it('gestisce elenchi nulli', () => {
      expect(normalizeRows(null)).toEqual([]);
    });
  });

  describe('columnClasses', () => {
    it('due campi 1-3 e 7-9: offset 0 e 3 (relativo al campo precedente)', () => {
      const row = [f('a', 0, 1, 3), f('b', 0, 7, 9)];
      expect(columnClasses(row, 0)).toEqual(['col-3']);
      expect(columnClasses(row, 1)).toEqual(['col-3', 'offset-3']);
    });
    it('offset iniziale', () => {
      expect(columnClasses([f('a', 0, 4, 6)], 0)).toEqual(['col-3', 'offset-3']);
    });
    it('xs non usa mai l\'infisso (col-xs-* non esiste in Bootstrap 5)', () => {
      expect(columnClasses([f('a', 0, 1, 6)], 0, 'xs')).toEqual(['col-6']);
      expect(columnClasses([f('a', 0, 3, 6)], 0, 'md')).toEqual(['col-md-4', 'offset-md-2']);
    });
  });

  describe('validateSpans', () => {
    it('rileva sovrapposizioni, limiti e intervalli invalidi', () => {
      expect(validateSpans([f('a', 0, 1, 6), f('b', 0, 6, 9)]).map(i => i.code)).toEqual(['OVERLAP']);
      expect(validateSpans([f('a', 0, 1, 13)]).map(i => i.code)).toEqual(['OUT_OF_RANGE']);
      expect(validateSpans([f('a', 0, 5, 3)]).map(i => i.code)).toEqual(['INVALID_SPAN']);
    });
    it('elenco valido -> nessun problema', () => {
      expect(validateSpans([f('a', 0, 1, 6), f('b', 0, 7, 12), f('c', 1, 1, 12)])).toEqual([]);
    });
  });

  describe('validateLayout', () => {
    it('campo duplicato nella stessa sezione e dispositivo', () => {
      const issues = validateLayout([{laptop: [f('a', 0, 1, 3), f('a', 1, 1, 3)]}]);
      expect(issues.map(i => i.code)).toContain('DUPLICATE_IN_SECTION');
    });
    it('campo in due sezioni, anche su dispositivi diversi', () => {
      const issues = validateLayout([{mobile: [f('a', 0, 1, 12)]}, {desktop: [f('a', 0, 1, 6)]}]);
      const multi = issues.find(i => i.code === 'FIELD_IN_MULTIPLE_SECTIONS')!;
      expect(multi.severity).toBe('error');
      expect(multi.field).toBe('a');
      expect(multi.sections).toEqual([0, 1]);
    });
    it('sezione senza campi: avviso, non errore', () => {
      const issues = validateLayout([{laptop: [f('a', 0, 1, 6)]}, {}]);
      expect(issues).toEqual([{code: 'EMPTY_SECTION', severity: 'warning', section: 1}]);
    });
    it('geometria non valida su un dispositivo', () => {
      const issues = validateLayout([{tablet: [f('a', 0, 1, 7), f('b', 0, 7, 12)]}]);
      expect(issues.some(i => i.code === 'OVERLAP' && i.device === 'tablet' && i.field === 'b' && i.row === 0)).toBeTrue();
    });
    it('righe vuote prima o fra le righe occupate: avviso per sezione e dispositivo', () => {
      const issues = validateLayout([{mobile: [f('a', 0, 1, 12), f('b', 2, 1, 12)], laptop: [f('a', 1, 1, 6), f('b', 1, 7, 12)]}]);
      expect(issues).toEqual([
        {code: 'EMPTY_ROW', severity: 'warning', section: 0, device: 'mobile'},
        {code: 'EMPTY_ROW', severity: 'warning', section: 0, device: 'laptop'}
      ]);
    });
    it('righe compattate da normalizeRows: nessun avviso', () => {
      expect(validateLayout([{mobile: normalizeRows([f('a', 0, 1, 12), f('b', 2, 1, 12)])}])).toEqual([]);
    });
    it('layout corretto -> nessun problema', () => {
      expect(validateLayout([
        {mobile: [f('a', 0, 1, 12)], laptop: [f('a', 0, 1, 6), f('b', 0, 7, 12)]},
        {laptop: [f('c', 0, 1, 12)]}
      ])).toEqual([]);
    });
  });
});
