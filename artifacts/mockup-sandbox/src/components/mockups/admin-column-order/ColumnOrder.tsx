import { useMemo, useRef, useState } from 'react';
import './_group.css';

type Kind = 'prop' | 'ref' | 'audit';
interface Col { name: string; label: string; kind: Kind; sample: [string, string]; }

// Colonne reali dell'entità "project" (Colonna di tabella attiva) nell'ordine effettivo di oggi.
const OPEN_COLUMN: Col = { name: 'title', label: 'Titolo', kind: 'prop', sample: ['PRJ-2026-014 Digitale PA', 'PRJ-2026-021 Rete scuole'] };
const INITIAL: Col[] = [
  { name: 'eutCode', label: 'Codice Eut', kind: 'prop', sample: ['EUT-4410', 'EUT-4432'] },
  { name: 'sapCode', label: 'Codice Sap', kind: 'prop', sample: ['SAP-88120', 'SAP-88197'] },
  { name: 'acronym', label: 'Sigla', kind: 'prop', sample: ['DIGIPA', 'RETESC'] },
  { name: 'orderCode', label: 'Codice Commessa', kind: 'prop', sample: ['C-26-031', 'C-26-047'] },
  { name: 'cup', label: 'Cup', kind: 'prop', sample: ['J81B2600', 'B43C2600'] },
  { name: 'cig', label: 'CIG', kind: 'prop', sample: ['9A1C33F2', 'Z0E3B712'] },
  { name: 'projectManager', label: 'Project Manager', kind: 'ref', sample: ['L. Ferri', 'M. Conti'] },
  { name: 'orderContact', label: 'Referente della commessa', kind: 'ref', sample: ['G. Russo', 'A. Galli'] },
  { name: 'secondContactPerson', label: 'Secondo referente', kind: 'ref', sample: ['—', 'S. Marino'] },
  { name: 'technicalContact', label: 'Referente tecnico', kind: 'ref', sample: ['P. Greco', 'P. Greco'] },
  { name: 'startDate', label: 'Data Inizio', kind: 'prop', sample: ['01/02/2026', '15/03/2026'] },
  { name: 'estimatedEndDate', label: 'Data di fine presunta', kind: 'prop', sample: ['31/12/2027', '30/06/2027'] },
  { name: 'effectiveDate', label: 'Decorrenza', kind: 'prop', sample: ['01/02/2026', '15/03/2026'] },
  { name: 'subject', label: 'Oggetto', kind: 'prop', sample: ['Servizi digitali', 'Connettività'] },
  { name: 'state', label: 'Stato', kind: 'prop', sample: ['In corso', 'Avviato'] },
  { name: 'paClient', label: 'Cliente', kind: 'ref', sample: ['Regione Lazio', 'Comune di Bari'] },
  { name: 'paContact', label: 'Referente PA', kind: 'ref', sample: ['R. Bianchi', 'F. Costa'] },
  { name: 'rup', label: 'RUP', kind: 'ref', sample: ['D. Riva', 'E. Fontana'] },
  { name: 'amendmentAgreement', label: 'Variazione della convenzione', kind: 'prop', sample: ['No', 'Sì'] },
  { name: 'client', label: 'Cliente', kind: 'ref', sample: ['Regione Lazio', 'Comune di Bari'] },
  { name: 'creationDate', label: 'Creato il', kind: 'audit', sample: ['12/01/2026 09:14', '02/03/2026 16:40'] },
  { name: 'creationUser', label: 'Creato da', kind: 'audit', sample: ['admin', 'm.conti'] },
  { name: 'modificationDate', label: 'Modificato il', kind: 'audit', sample: ['28/11/2026 11:02', '01/12/2026 08:55'] },
  { name: 'modificationUser', label: 'Modificato da', kind: 'audit', sample: ['l.ferri', 'admin'] },
];
const KIND_LABEL: Record<Kind, string> = { prop: 'Proprietà', ref: 'Riferimento', audit: 'Audit' };
const I = ({ n }: { n: string }) => <span className="mi" aria-hidden="true">{n}</span>;

export function ColumnOrder() {
  const [cols, setCols] = useState<Col[]>(INITIAL);
  const [drag, setDrag] = useState<number | null>(null);
  const [over, setOver] = useState<number | null>(null);
  const [flash, setFlash] = useState<string | null>(null);
  const timer = useRef<number>();
  const initialIndex = useMemo(() => new Map(INITIAL.map((c, i) => [c.name, i])), []);
  const dirty = cols.some((c, i) => initialIndex.get(c.name) !== i);

  const move = (from: number, to: number) => {
    if (to < 0 || to >= cols.length || from === to) return;
    const next = [...cols];
    const [item] = next.splice(from, 1);
    next.splice(to, 0, item);
    setCols(next);
    setFlash(item.name);
    window.clearTimeout(timer.current);
    timer.current = window.setTimeout(() => setFlash(null), 700);
  };

  const preview = [OPEN_COLUMN, ...cols];

  return (
    <div className="co-page">
      <header className="co-top">
        <I n="apps" />
        <div className="co-logo">
          <svg width="26" height="26" viewBox="0 0 26 26" aria-hidden="true"><polygon points="7,2 19,2 25,13 19,24 7,24 1,13" fill="none" stroke="#23445c" strokeWidth="2.6" strokeLinejoin="round" /></svg>
          Sinergi@
        </div>
        <div className="co-avatar">AG</div>
      </header>

      <main className="co-body">
        <div className="co-head">
          <div><h1>project</h1><small>ENTITY</small></div>
          <div className="co-audit">
            <div><strong>Creazione</strong> 03/12/2026 10:53 <strong>admin</strong></div>
            <div><strong>Ultima modifica</strong> 03/12/2026 10:53 <strong>admin</strong></div>
          </div>
        </div>

        <section className="co-card">
          {/* Parte esistente del form, invariata: solo come contesto */}
          <div className="co-context" aria-hidden="true">
            <div className="co-toggles">
              <div className="co-toggle"><span className="co-switch" />Entità cartella</div>
              <div className="co-toggle"><span className="co-switch" />Visibile nel catalogo Client</div>
              <div className="co-toggle"><span className="co-switch" />Mostra colonne di audit nelle liste</div>
              <div className="co-toggle"><span className="co-switch off" />Mostra la colonna Cartelle</div>
              <div className="co-toggle"><span className="co-switch" />Consenti di nascondere la colonna</div>
            </div>
            <div className="co-field"><label>Campo per Apri*</label><span>Titolo</span></div>
            <p className="co-hint">Il campo diventa il collegamento che apre la scheda dalle liste del Client.</p>
          </div>

          {/* NUOVA SEZIONE */}
          <div className="co-new">
            <div className="co-new-head">
              <I n="view_column" />
              <div>
                <h2>Ordine delle colonne nelle liste <span className="co-badge">NUOVO</span></h2>
                <p>
                  Trascina le colonne o usa le frecce. L'ordine vale per la lista dell'entità, la Ricerca e la
                  pagina Cartelle del Client. La form, il layout e le finestre di scelta non cambiano.
                </p>
              </div>
              <div className="co-head-actions">
                {dirty && <span className="co-dirty"><I n="edit" />Ordine modificato: verrà applicato con Salva</span>}
                <button type="button" className="co-btn-text" disabled={!dirty} onClick={() => setCols(INITIAL)}>
                  <I n="restart_alt" />Ripristina ordine attuale
                </button>
              </div>
            </div>

            <div className="co-grid">
              <div className="co-list-wrap">
                <div className="co-list-title"><span>Colonne visibili in tabella</span><span>{cols.length + 1} colonne</span></div>
                <ol className="co-list">
                  <li className="co-row is-locked" title="Il campo per Apri è sempre la prima colonna">
                    <span className="co-handle"><I n="lock" /></span>
                    <span className="co-pos">1</span>
                    <span className="co-name"><b>{OPEN_COLUMN.label}</b><code>{OPEN_COLUMN.name}</code></span>
                    <span className="co-chip open"><I n="open_in_new" />Apri · sempre prima</span>
                  </li>
                  {cols.map((c, i) => {
                    const moved = initialIndex.get(c.name) !== i;
                    return (
                      <li
                        key={c.name}
                        className={`co-row${drag === i ? ' is-drag' : ''}${over === i && drag !== i ? ' is-over' : ''}${moved ? ' is-moved' : ''}`}
                        draggable
                        onDragStart={() => setDrag(i)}
                        onDragOver={e => { e.preventDefault(); setOver(i); }}
                        onDragLeave={() => setOver(o => (o === i ? null : o))}
                        onDrop={e => { e.preventDefault(); if (drag !== null) move(drag, i); setDrag(null); setOver(null); }}
                        onDragEnd={() => { setDrag(null); setOver(null); }}
                      >
                        <span className="co-handle"><I n="drag_indicator" /></span>
                        <span className="co-pos">{i + 2}</span>
                        <span className="co-name"><b>{c.label}</b><code>{c.name}</code></span>
                        <span className={`co-chip ${c.kind}`}>{KIND_LABEL[c.kind]}</span>
                        <button type="button" className="co-icon-btn" aria-label={`Sposta ${c.label} su`} disabled={i === 0} onClick={() => move(i, i - 1)}><I n="arrow_upward" /></button>
                        <button type="button" className="co-icon-btn" aria-label={`Sposta ${c.label} giù`} disabled={i === cols.length - 1} onClick={() => move(i, i + 1)}><I n="arrow_downward" /></button>
                        <button type="button" className="co-icon-btn" aria-label={`Porta ${c.label} in cima`} disabled={i === 0} onClick={() => move(i, 0)}><I n="vertical_align_top" /></button>
                      </li>
                    );
                  })}
                </ol>
                <div className="co-excluded">
                  <strong>Non in elenco:</strong> 17 proprietà senza «Colonna di tabella» e la colonna
                  Cartelle (spenta sopra). Quando si attivano, compaiono in fondo a questo elenco.
                </div>
              </div>

              <div className="co-preview">
                <div className="co-list-title"><span>Anteprima della lista nel Client</span><span>prime 2 righe di esempio</span></div>
                <div className="co-preview-frame">
                  <div className="co-preview-bar"><I n="list" />Progetto · 2 risultati</div>
                  <div className="co-table-scroll">
                    <table className="co-table">
                      <thead>
                        <tr>
                          {preview.map((c, i) => (
                            <th key={c.name} className={`${i === 0 ? 'sticky ' : ''}${flash === c.name ? 'flash' : ''}`}>{c.label}</th>
                          ))}
                        </tr>
                      </thead>
                      <tbody>
                        {[0, 1].map(r => (
                          <tr key={r}>
                            {preview.map((c, i) => (
                              <td key={c.name} className={i === 0 ? 'sticky link' : ''}>{c.sample[r]}</td>
                            ))}
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>

                <div className="co-rules">
                  <div className="co-rule"><I n="push_pin" /><span>Il campo per Apri resta sempre primo. Se attiva, la colonna Cartelle lo segue subito.</span></div>
                  <div className="co-rule"><I n="playlist_add" /><span>Le colonne attivate in seguito si aggiungono in fondo, senza alterare l'ordine scelto.</span></div>
                  <div className="co-rule"><I n="drive_file_rename_outline" /><span>Se si rinomina o elimina una proprietà, l'elenco si aggiorna automaticamente.</span></div>
                  <div className="co-rule"><I n="visibility_off" /><span>L'utente del Client può ancora nascondere le colonne consentite: l'ordine resta questo.</span></div>
                </div>
              </div>
            </div>
          </div>

          <div className="co-actions">
            <button type="button" className="co-btn ghost">ANNULLA</button>
            <button type="button" className="co-btn primary">SALVA</button>
          </div>
        </section>
      </main>

      <footer className="co-footer">
        Copyright (c): CSA S.c.p.a. Tutti i diritti riservati.<br />
        Il funzionamento di Sinergi@ è reso possibile dal software Open Source.
      </footer>
    </div>
  );
}
