import { useMemo, useState } from 'react';
import './_group.css';
import './EntityForm.css';

type Kind = 'prop' | 'ref' | 'audit';
type Column = { name: string; label: string; kind: Kind; sample: [string, string] };
type Values = {
  entityName: string; parentId: string; labelSingleIT: string; labelSingleEN: string;
  labelMultiIT: string; labelMultiEN: string; icon: string; color: string;
  searchable: boolean; creatable: boolean; sinergiaDoc: boolean; sinergiaNote: boolean;
  sinergiaAttachment: boolean; sinergiaTag: boolean; sinergiaFolder: boolean;
  showInClientCatalog: boolean; showAuditColumns: boolean;
  foldersVisible: boolean; foldersHideable: boolean; openPropertyName: string;
  defaultLayoutId: string; validationRuleId: string; securityRuleId: string;
  titleRuleId: string; templateHtml: string; defaultWorkflowId: string; jsScript: string;
};

const OPEN: Column = { name: 'title', label: 'Titolo', kind: 'prop', sample: ['PRJ-2026-014 Digitale PA', 'PRJ-2026-021 Rete scuole'] };
const ORIGINAL_COLUMNS: Column[] = [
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
const ALL_COLUMNS = [...ORIGINAL_COLUMNS.slice(0, 20), OPEN, ...ORIGINAL_COLUMNS.slice(20)];
const initialValues: Values = {
  entityName: 'project', parentId: '', labelSingleIT: 'Progetto', labelSingleEN: 'Project',
  labelMultiIT: 'Progetti', labelMultiEN: 'Projects', icon: 'work_outline', color: '#2f7d95',
  searchable: true, creatable: true, sinergiaDoc: true, sinergiaNote: true,
  sinergiaAttachment: true, sinergiaTag: false, sinergiaFolder: true,
  showInClientCatalog: true, showAuditColumns: false, foldersVisible: false, foldersHideable: true,
  openPropertyName: 'title', defaultLayoutId: '', validationRuleId: 'project-valid',
  securityRuleId: 'project-create', titleRuleId: '', templateHtml: 'project-summary.html',
  defaultWorkflowId: 'project-approval', jsScript: `// Precaricamento della scheda progetto
const project = context.entity;

if (!project.title) {
  project.title = project.acronym || 'Nuovo progetto';
}

return project;`,
};
const KIND_LABEL: Record<Kind, string> = { prop: 'Proprietà', ref: 'Riferimento', audit: 'Audit' };
const SECTIONS = [
  ['identity', 'Identità e lingue'], ['capabilities', 'Funzioni e visibilità'],
  ['list-settings', 'Impostazioni elenco'], ['rules', 'Regole e workflow'],
  ['script', 'Precaricamento'], ['audit', 'Audit e gestione'],
] as const;

function Toggle({ checked, onChange, title, detail }: { checked: boolean; onChange: (value: boolean) => void; title: string; detail?: string }) {
  return <button type="button" className="ef-toggle" role="switch" aria-checked={checked} onClick={() => onChange(!checked)}>
    <span><strong>{title}</strong>{detail && <small>{detail}</small>}</span><span className="ef-switch" aria-hidden="true" />
  </button>;
}

export function EntityForm() {
  const [values, setValues] = useState<Values>(initialValues);
  const [columns, setColumns] = useState<Column[]>(ALL_COLUMNS);
  const [dragIndex, setDragIndex] = useState<number | null>(null);
  const [overIndex, setOverIndex] = useState<number | null>(null);
  const [activeSection, setActiveSection] = useState('identity');
  const [toast, setToast] = useState('');
  const [feedback, setFeedback] = useState('');
  const [feedbackError, setFeedbackError] = useState(false);
  const [syncStatus, setSyncStatus] = useState<'PROCESSED' | 'ERROR' | 'PENDING'>('PROCESSED');
  const [syncError, setSyncError] = useState('Il servizio di sincronizzazione non ha risposto. Nessuna modifica è stata applicata.');
  const [showAllColumns, setShowAllColumns] = useState(true);
  const [attemptedSave, setAttemptedSave] = useState(false);
  const [published, setPublished] = useState(false);

  const set = (key: keyof Values, value: string | boolean) => setValues(current => ({ ...current, [key]: value }));
  const notify = (message: string) => {
    setToast(message);
    window.setTimeout(() => setToast(''), 3300);
  };
  const initialOrder = useMemo(() => new Map(ALL_COLUMNS.map((column, index) => [column.name, index])), []);
  const orderChanged = columns.some((column, index) => initialOrder.get(column.name) !== index);
  const dirty = orderChanged || JSON.stringify(values) !== JSON.stringify(initialValues);
  const foldersInvalid = values.foldersVisible === false && values.foldersHideable === false;
  const nameInvalid = !/^[A-Za-z][A-Za-z0-9_]*$/.test(values.entityName);
  const requiredMissing = !values.labelSingleIT.trim() || !values.labelSingleEN.trim() || !values.labelMultiIT.trim() || !values.labelMultiEN.trim();
  const openRequired = true;
  const openMissing = openRequired && !values.openPropertyName;
  const invalid = nameInvalid || requiredMissing || foldersInvalid || openMissing;

  const moveColumn = (from: number, to: number) => {
    if (to < 0 || to >= activeColumns.length || from === to) return;
    const source = activeColumns[from].name;
    const target = activeColumns[to].name;
    setColumns(current => {
      const next = [...current];
      const sourceIndex = next.findIndex(c => c.name === source);
      const targetIndex = next.findIndex(c => c.name === target);
      const [item] = next.splice(sourceIndex, 1);
      next.splice(targetIndex, 0, item);
      return next;
    });
  };
  const updateAuditColumns = (enabled: boolean) => {
    set('showAuditColumns', enabled);
    // The four real audit columns remain in their chosen relative order; disabling hides them from this list.
  };
  const openColumn = ALL_COLUMNS.find(column => column.name === values.openPropertyName);
  const activeColumns = columns.filter(column =>
    column.name !== values.openPropertyName && (column.kind !== 'audit' || values.showAuditColumns));
  const selectParent = (parentId: string) => {
    set('parentId', parentId);
  };
  const goToSection = (id: string) => {
    setActiveSection(id);
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };
  const save = () => {
    setAttemptedSave(true);
    setFeedbackError(false);
    if (invalid) {
      setFeedback('Controlla i campi evidenziati prima di salvare.');
      setFeedbackError(true);
      document.getElementById(nameInvalid || requiredMissing ? 'identity' : 'list-settings')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      return;
    }
    setFeedback('Simulazione: nessun dato reale modificato.');
  };
  const cancel = () => {
    setValues({ ...initialValues });
    setColumns([...ALL_COLUMNS]);
    setFeedback('Modifiche locali annullate. Nessun dato reale modificato.');
    setFeedbackError(false);
    setAttemptedSave(false);
  };
  const retrySync = () => {
    setSyncStatus('PENDING');
    setSyncError('');
    window.setTimeout(() => {
      setSyncStatus('PROCESSED');
      setSyncError('');
    }, 1000);
  };

  const field = (label: string, key: keyof Values, options?: { required?: boolean; hint?: string; placeholder?: string; mono?: boolean }) => (
    <div className="ef-field">
      <label htmlFor={String(key)}>{label}{options?.required && <em> *</em>}</label>
      <input id={String(key)} className={`ef-input${options?.mono ? ' ef-mono' : ''}`} value={String(values[key])}
        placeholder={options?.placeholder} onChange={event => set(key, event.target.value)} />
      {options?.hint && <p className="ef-help">{options.hint}</p>}
    </div>
  );

  return <div className="ef-page">
    <header className="ef-topbar">
      <div className="ef-brandmark"><span className="ef-mark" aria-hidden="true" />Sinergia <span style={{ fontWeight: 400, color: '#81929b' }}>Admin</span></div>
      <div className="ef-top-right"><span className="ef-crumb">Amministrazione&nbsp; / &nbsp;Entità</span><span>Admin</span><span className="ef-avatar">AG</span></div>
    </header>
    <div className="ef-shell">
      <div className="ef-breadcrumb"><span>Gestione entità</span><span>/</span><strong>project</strong></div>
      <p className="ef-demo-note">Proposta interattiva · Dati dimostrativi. Nessuna operazione modifica l’applicazione reale.</p>
      <div className="ef-heading">
        <div><div className="ef-eyebrow">Configurazione entità</div><h1>project</h1><p>Definizione, comportamento e presentazione dell’entità.</p></div>
        <div className="ef-statuses"><span className={`ef-pill ${published ? 'live' : 'draft'}`}><span className="ef-dot" />{published ? 'Pubblicata · simulazione' : 'Bozza'}</span>{dirty && <span className="ef-pill"><span className="ef-dot" />Modifiche locali</span>}</div>
      </div>
      <section className="ef-audit-strip" aria-label="Audit dell'entità">
        <div className="ef-audit-item"><b>Creata</b><span>03/12/2026, 10:53</span><span>da <b>admin</b></span></div>
        <div className="ef-audit-item"><b>Ultima modifica</b><span>03/12/2026, 10:53</span><span>da <b>admin</b></span></div>
      </section>
      <div className={`ef-sync ${syncStatus === 'ERROR' ? 'error' : syncStatus === 'PENDING' ? 'pending' : ''}`} role="status" aria-live="polite">
        <span aria-hidden="true">{syncStatus === 'PROCESSED' ? '●' : syncStatus === 'ERROR' ? '!' : '◌'}</span>
        <strong>Sincronizzazione</strong>
        <span>{syncStatus === 'PROCESSED' ? 'Completata' : syncStatus === 'PENDING' ? 'Nuovo tentativo in corso' : 'Errore'}</span>
        {syncStatus === 'ERROR' && <span>{syncError}</span>}
        {syncStatus === 'ERROR' && <button type="button" className="ef-text-button" onClick={retrySync}>Riprova</button>}
        {syncStatus === 'PENDING' && <small>Attendere…</small>}
        {syncStatus === 'PROCESSED' && <button type="button" className="ef-text-button" onClick={() => { setSyncStatus('ERROR'); setSyncError('Errore dimostrativo: il Client non è temporaneamente raggiungibile.'); }}>Prova stato di errore</button>}
      </div>

      <div className="ef-layout">
        <aside className="ef-sidebar" aria-label="Navigazione sezioni">
          <div className="ef-side-caption">In questa scheda</div>
          <nav className="ef-nav">
            {SECTIONS.map(([id, label], index) => <button key={id} className={activeSection === id ? 'active' : ''} onClick={() => goToSection(id)}>
              <span className="ef-nav-index">{String(index + 1).padStart(2, '0')}</span>{label}
            </button>)}
          </nav>
          <div className="ef-related">
            <div className="ef-side-caption">Gestione correlata</div>
            {['Proprietà', 'Proprietà strutturate', 'Contenuti', 'Layout', 'Permessi', 'Azioni', 'Job', 'Policy', 'Workflow'].map(label =>
              <button type="button" key={label} onClick={() => notify(`${label}: apertura simulata. Nessuna navigazione o modifica reale.`)}>{label}<span>↗</span></button>)}
          </div>
        </aside>

        <main className="ef-main">
          <section className="ef-card" id="identity">
            <div className="ef-card-head"><div className="ef-card-title"><span className="ef-section-no">01</span><div><h2>Identità e lingue</h2><p>Nome tecnico, tipo di base e denominazioni mostrate agli utenti.</p></div></div></div>
            <div className="ef-card-body">
              <div className="ef-fields">
                {field('Nome entità', 'entityName', { required: true, mono: true, hint: 'Nome tecnico: inizia con una lettera; sono ammessi lettere, numeri e underscore.' })}
                <div className="ef-field"><label htmlFor="parentId">Tipo base</label>
                  <select id="parentId" className="ef-select" value={values.parentId} onChange={event => selectParent(event.target.value)}>
                    <option value="">Nessun tipo base</option><option value="document">Documento (document)</option><option value="folder">Cartella (folder)</option><option value="task">Attività (task)</option>
                  </select><p className="ef-help">Eredita struttura e comportamento dall’entità selezionata.</p>
                </div>
                <div className="ef-field"><label htmlFor="labelSingleIT">Etichetta singolare · Italiano <em>*</em></label><input id="labelSingleIT" className="ef-input" value={values.labelSingleIT} onChange={e => set('labelSingleIT', e.target.value)} /></div>
                <div className="ef-field"><label htmlFor="labelSingleEN">Etichetta singolare · English <em>*</em></label><input id="labelSingleEN" className="ef-input" value={values.labelSingleEN} onChange={e => set('labelSingleEN', e.target.value)} /></div>
                <div className="ef-field"><label htmlFor="labelMultiIT">Etichetta plurale · Italiano <em>*</em></label><input id="labelMultiIT" className="ef-input" value={values.labelMultiIT} onChange={e => set('labelMultiIT', e.target.value)} /></div>
                <div className="ef-field"><label htmlFor="labelMultiEN">Etichetta plurale · English <em>*</em></label><input id="labelMultiEN" className="ef-input" value={values.labelMultiEN} onChange={e => set('labelMultiEN', e.target.value)} /></div>
                <div className="ef-field"><label htmlFor="icon">Icona</label><div className="ef-inline"><input id="icon" className="ef-input ef-mono" value={values.icon} onChange={e => set('icon', e.target.value)} /><button type="button" className="ef-icon-btn" aria-label="Informazioni sull'icona" onClick={() => notify('Usa il nome di un’icona Material, ad esempio work_outline.')}>Info</button></div><p className="ef-help">Nome dell’icona Material da mostrare nel menu.</p></div>
                <div className="ef-field"><label htmlFor="color">Colore icona</label><div className="ef-color-input"><span className="ef-color-swatch" style={{ background: /^#[0-9a-f]{6}$/i.test(values.color) ? values.color : '#2f7d95' }} /><input id="color" className="ef-input ef-mono" value={values.color} onChange={e => set('color', e.target.value)} /></div></div>
              </div>
              {attemptedSave && nameInvalid && <p className="ef-error">Formato non valido. Usa lettere, numeri e underscore; il primo carattere deve essere una lettera.</p>}
              {attemptedSave && requiredMissing && <p className="ef-error">Compila tutte e quattro le etichette obbligatorie.</p>}
              {values.parentId && <div className="ef-notice" role="status">Hai cambiato il tipo base. Le impostazioni ereditate potrebbero essere ricalcolate al salvataggio.</div>}
            </div>
          </section>

          <section className="ef-card" id="capabilities">
            <div className="ef-card-head"><div className="ef-card-title"><span className="ef-section-no">02</span><div><h2>Funzioni e visibilità</h2><p>Attiva le capacità dell’entità e i punti in cui è disponibile.</p></div></div></div>
            <div className="ef-card-body">
              <div className="ef-toggle-grid">
                <Toggle checked={values.searchable} onChange={v => set('searchable', v)} title="Ricercabile" detail="Inclusa nella ricerca." />
                <Toggle checked={values.creatable} onChange={v => set('creatable', v)} title="Creabile" detail="Consente la creazione di nuove istanze." />
                <Toggle checked={values.sinergiaDoc} onChange={v => set('sinergiaDoc', v)} title="Sinergia Doc" detail="Gestione documentale." />
                <Toggle checked={values.sinergiaNote} onChange={v => set('sinergiaNote', v)} title="Note" detail="Abilita le note sull'entità." />
                <Toggle checked={values.sinergiaAttachment} onChange={v => set('sinergiaAttachment', v)} title="Allegati" detail="Abilita gli allegati." />
                <Toggle checked={values.sinergiaTag} onChange={v => set('sinergiaTag', v)} title="Tag" detail="Abilita classificazione con tag." />
                <Toggle checked={values.sinergiaFolder} onChange={v => set('sinergiaFolder', v)} title="Entità cartella" detail="Usata per organizzare istanze." />
                <Toggle checked={values.showInClientCatalog} onChange={v => set('showInClientCatalog', v)} title="Catalogo Client" detail="Visibile nel catalogo Client." />
                <Toggle checked={values.showAuditColumns} onChange={updateAuditColumns} title="Colonne di audit" detail="Aggiunge i campi audit alle liste." />
              </div>
            </div>
          </section>

          <section className="ef-card" id="list-settings">
            <div className="ef-card-head"><div className="ef-card-title"><span className="ef-section-no">03</span><div><h2>Impostazioni elenco</h2><p>Colonna cartelle, campo che apre la scheda e ordine delle colonne.</p></div></div></div>
            <div className="ef-card-body">
              <p className="ef-help" style={{ margin: '0 0 9px' }}>Colonna virtuale «Cartelle» nelle tabelle Client.</p>
              <div className="ef-toggle-grid" style={{ gridTemplateColumns: 'repeat(2,minmax(0,1fr))' }}>
                <Toggle checked={values.foldersVisible} onChange={v => set('foldersVisible', v)} title="Mostra la colonna Cartelle" detail="Aggiunge la colonna alle liste." />
                <Toggle checked={values.foldersHideable} onChange={v => set('foldersHideable', v)} title="Consenti di nasconderla" detail="L'utente può nasconderla nelle preferenze." />
              </div>
              {foldersInvalid && <p className="ef-error" role="alert">Una colonna permanente non può essere inizialmente invisibile. Attiva «Mostra la colonna Cartelle» oppure consenti di nasconderla.</p>}
              {attemptedSave && openMissing && <p className="ef-error" role="alert">Seleziona il campo da usare per aprire la scheda.</p>}
              <div className="ef-field" style={{ marginTop: 14 }}>
                <label htmlFor="openPropertyName">Campo per Apri <em>*</em></label>
                <select id="openPropertyName" className="ef-select" value={values.openPropertyName} onChange={e => set('openPropertyName', e.target.value)}>
                  <option value="">Seleziona una proprietà</option><option value="title">Titolo (title)</option><option value="acronym">Sigla (acronym)</option><option value="orderCode">Codice Commessa (orderCode)</option>
                </select><p className="ef-help">Questo campo diventa il collegamento che apre la scheda dalle liste del Client. È sempre la prima colonna; non viene incluso nel riordino.</p>
              </div>
              <div className="ef-subpanel">
                <div className="ef-subpanel-head"><strong>Ordine delle colonne nelle liste</strong><span>Ricerca · liste entità · Cartelle Client</span></div>
                <div className="ef-order-intro"><strong>Ordine separato dai campi della form.</strong> Trascina una riga o usa i controlli accessibili per riordinare. Il campo per Apri resta primo; se Cartelle è attiva viene subito dopo. Le colonne audit seguono l’opzione sopra.</div>
                <div className="ef-order-toolbar">
                  <strong>{activeColumns.length + 1 + (values.foldersVisible ? 1 : 0)} colonne nell’ordine · {activeColumns.length} riordinabili</strong>
                  <button type="button" className="ef-text-button" disabled={!orderChanged} onClick={() => setColumns([...ALL_COLUMNS])}>Ripristina ordine iniziale</button>
                </div>
                {showAllColumns && <ol className="ef-order-list" aria-label="Ordine colonne">
                  <li className="ef-order-row frozen" title="Il campo per Apri è sempre la prima colonna">
                    <span className="ef-grip">⌑</span><span className="ef-order-pos">1</span><span className="ef-order-name"><b>{openColumn?.label || 'Seleziona il campo per Apri'}</b><code>{openColumn?.name}</code></span><span className="ef-kind open">Apri · fissata</span><span />
                  </li>
                  {values.foldersVisible && <li className="ef-order-row frozen" title="Cartelle segue sempre il campo per Apri">
                    <span className="ef-grip">⌑</span><span className="ef-order-pos">2</span><span className="ef-order-name"><b>Cartelle</b><code>folders</code></span><span className="ef-kind open">Cartelle · fissata</span><span />
                  </li>}
                  {activeColumns.map((column, index) => <li key={column.name} className={`ef-order-row${dragIndex === index ? ' dragging' : ''}${overIndex === index && dragIndex !== index ? ' over' : ''}`}
                    draggable onDragStart={() => setDragIndex(index)} onDragOver={event => { event.preventDefault(); setOverIndex(index); }}
                    onDragLeave={() => setOverIndex(current => current === index ? null : current)}
                    onDrop={event => { event.preventDefault(); if (dragIndex !== null) moveColumn(dragIndex, index); setDragIndex(null); setOverIndex(null); }}
                    onDragEnd={() => { setDragIndex(null); setOverIndex(null); }}
                    onKeyDown={event => {
                      if (event.altKey && event.key === 'ArrowUp') { event.preventDefault(); moveColumn(index, index - 1); }
                      if (event.altKey && event.key === 'ArrowDown') { event.preventDefault(); moveColumn(index, index + 1); }
                    }} tabIndex={0} aria-label={`${column.label}, ${column.name}. Alt più freccia su o giù per spostare.`}>
                    <span className="ef-grip" aria-hidden="true">⠿</span><span className="ef-order-pos">{index + 2 + (values.foldersVisible ? 1 : 0)}</span>
                    <span className="ef-order-name"><b>{column.label}</b><code>{column.name}</code></span>
                    <span className={`ef-kind${column.kind === 'audit' ? ' audit' : ''}`}>{KIND_LABEL[column.kind]}</span>
                    <button type="button" className="ef-move" aria-label={`Sposta ${column.label} (${column.name}) su`} disabled={index === 0} onClick={() => moveColumn(index, index - 1)}>↑</button>
                    <button type="button" className="ef-move" aria-label={`Sposta ${column.label} (${column.name}) giù`} disabled={index === activeColumns.length - 1} onClick={() => moveColumn(index, index + 1)}>↓</button>
                    <button type="button" className="ef-move top" aria-label={`Porta ${column.label} (${column.name}) in cima`} disabled={index === 0} onClick={() => moveColumn(index, 0)}>⇡</button>
                  </li>)}
                </ol>}
                {showAllColumns && <div className="ef-order-foot"><span>Proprietà senza «Colonna di tabella» non compaiono. Nuove colonne attivate vengono aggiunte in fondo.</span><span>Ordine modificato: {orderChanged ? 'sì' : 'no'}</span></div>}
                <button type="button" className="ef-text-button" onClick={() => setShowAllColumns(value => !value)}>{showAllColumns ? 'Comprimi elenco' : `Mostra elenco completo (${activeColumns.length + 1 + (values.foldersVisible ? 1 : 0)})`}</button>
                {!showAllColumns && <p className="ef-help">Riepilogo corrente: {[openColumn?.label || 'Campo per Apri da scegliere', ...(values.foldersVisible ? ['Cartelle'] : []), ...activeColumns.slice(0, 5).map(column => column.label)].join(' → ')}{activeColumns.length > 5 ? ' → …' : ''}</p>}
              </div>
            </div>
          </section>

          <section className="ef-card" id="rules">
            <div className="ef-card-head"><div className="ef-card-title"><span className="ef-section-no">04</span><div><h2>Regole e workflow</h2><p>Regole applicate in validazione, creazione e composizione del titolo.</p></div></div></div>
            <div className="ef-card-body">
              <div className="ef-rule-grid">
                <div className="ef-field"><label htmlFor="validationRuleId">Regola di validazione</label><select id="validationRuleId" className="ef-select" value={values.validationRuleId} onChange={e => set('validationRuleId', e.target.value)}><option value="">Nessuna regola</option><option value="project-valid">Verifica dati progetto</option><option value="required-dates">Date obbligatorie</option></select><p className="ef-help">Controllo dei dati dell'entità.</p></div>
                <div className="ef-field"><label htmlFor="securityRuleId">Regola di creazione/salvataggio</label><select id="securityRuleId" className="ef-select" value={values.securityRuleId} onChange={e => set('securityRuleId', e.target.value)}><option value="">Nessuna regola</option><option value="project-create">Creazione progetto</option><option value="project-init">Inizializzazione progetto</option></select><div className="ef-rule-note">Esegue il salvataggio tramite regola; non definisce l’autorizzazione o i permessi.</div></div>
                <div className="ef-field"><label htmlFor="titleRuleId">Regola del titolo</label><select id="titleRuleId" className="ef-select" value={values.titleRuleId} onChange={e => set('titleRuleId', e.target.value)}><option value="">Nessuna regola</option><option value="project-title">Titolo da sigla e commessa</option><option value="project-label">Titolo descrittivo</option></select><p className="ef-help">Determina come viene composto il titolo dell’istanza.</p></div>
                <div className="ef-field"><label htmlFor="defaultLayoutId">Layout predefinito</label><select id="defaultLayoutId" className="ef-select" value={values.defaultLayoutId} onChange={e => set('defaultLayoutId', e.target.value)}><option value="">Nessuno – usa il primo disponibile</option><option value="project-detail">Scheda progetto</option><option value="project-compact">Progetto compatto</option></select><p className="ef-help">Selezionando «Nessuno» viene usato il primo layout disponibile.</p></div>
                <div className="ef-field"><label htmlFor="templateHtml">Template HTML</label><input id="templateHtml" className="ef-input ef-mono" disabled value={values.templateHtml} /><p className="ef-help">Campo gestito dal sistema, non modificabile da questa form.</p></div>
                <div className="ef-field"><label htmlFor="defaultWorkflowId">Workflow predefinito</label><select id="defaultWorkflowId" className="ef-select" value={values.defaultWorkflowId} onChange={e => set('defaultWorkflowId', e.target.value)}><option value="">Nessun workflow</option><option value="project-approval">Approvazione progetto (approval)</option><option value="project-delivery">Avanzamento progetto (delivery)</option></select></div>
              </div>
            </div>
          </section>

          <section className="ef-card" id="script">
            <div className="ef-card-head"><div className="ef-card-title"><span className="ef-section-no">05</span><div><h2>Script di precaricamento</h2><p>JavaScript eseguito durante il precaricamento dell’entità.</p></div></div></div>
            <div className="ef-card-body">
              <label className="ef-label" htmlFor="jsScript">Script JavaScript</label>
              <div className="ef-code-wrap"><div className="ef-codebar"><span>Precaricamento · JavaScript</span><span>Indentazione: 2 spazi</span></div><textarea id="jsScript" className="ef-textarea ef-code" spellCheck={false} value={values.jsScript} onChange={e => set('jsScript', e.target.value)} /></div>
              <p className="ef-help">Lo script viene mantenuto integralmente nella configurazione dell'entità.</p>
            </div>
          </section>

          <section className="ef-card" id="audit">
            <div className="ef-card-head"><div className="ef-card-title"><span className="ef-section-no">06</span><div><h2>Audit e gestione</h2><p>Informazioni di sistema separate dai controlli modificabili.</p></div></div></div>
            <div className="ef-card-body">
              <div className="ef-audit-note">Le date e gli utenti riportati in alto sono metadati di audit, non campi editabili della configurazione. La pubblicazione è disponibile solo per le bozze.</div>
              <div style={{ marginTop: 13 }} className="ef-related-banner">
                {['Proprietà', 'Proprietà strutturate', 'Contenuti', 'Layout', 'Permessi', 'Azioni', 'Job', 'Policy', 'Workflow'].map(label =>
                  <button type="button" className="ef-related-chip" key={label} onClick={() => notify(`${label}: gestione correlata solo dimostrativa.`)}>{label}<span>›</span></button>)}
              </div>
            </div>
          </section>

          <div className="ef-actions">
            <div className="ef-action-left"><button type="button" className="ef-btn" onClick={cancel}>ANNULLA</button><button type="button" className="ef-btn danger" onClick={() => {
              if (window.confirm('Eliminazione simulata. Confermi? Nessun dato reale verrà eliminato.')) notify('Simulazione: nessun dato reale modificato.');
            }}>ELIMINA</button></div>
            {feedback && <div className={`ef-save-feedback${feedbackError ? ' error' : ''}`} role="status">{feedback}</div>}
        <div className="ef-action-right">{!published && <button type="button" className="ef-btn publish" onClick={() => {
          if (invalid) { save(); return; }
          setPublished(true);
          notify('Pubblicazione simulata: nessun dato reale modificato.');
        }}>PUBBLICA</button>}<button type="button" className="ef-btn primary" onClick={save}>SALVA</button></div>
          </div>
        </main>
      </div>
    </div>
    <footer className="ef-footer">Sinergi@ · Copyright CSA S.c.p.a. · Il funzionamento di Sinergi@ è reso possibile dal software Open Source.</footer>
    {toast && <div className="ef-toast" role="status">{toast}</div>}
  </div>;
}
