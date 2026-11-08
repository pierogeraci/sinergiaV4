import { useMemo, useState, type FormEvent } from 'react';
import './home.css';

type RecordRow = {
  id: string;
  entity: string;
  description: string;
  project: string;
  kind: string;
  document: string;
  linked: string;
  modified: string;
  status?: 'Aperto' | 'Chiuso';
  owner?: string;
  fields?: Record<string, string>;
};

const entities = ['Acquisti', 'Convenzione', 'Mail (PEO)', 'Offerta Progettuale', 'PEC', 'Protocollo Ingresso', 'Protocollo Interno', 'Protocollo Uscita'];
const entityFields: Record<string, { key: string; label: string }[]> = {
  'Acquisti': [{ key: 'field:procedure', label: 'Procedura' }, { key: 'field:cig', label: 'CIG' }, { key: 'field:amount', label: 'Importo' }],
  'Convenzione': [{ key: 'field:contractor', label: 'Contraente' }, { key: 'field:validity', label: 'Validità' }, { key: 'field:state', label: 'Stato' }],
  'Mail (PEO)': [{ key: 'field:sender', label: 'Mittente' }, { key: 'field:recipient', label: 'Destinatario' }, { key: 'field:sent', label: 'Data invio' }],
  'Offerta Progettuale': [{ key: 'field:supplier', label: 'Fornitore' }, { key: 'field:amount', label: 'Importo' }, { key: 'field:version', label: 'Versione' }],
  'PEC': [{ key: 'field:protocol', label: 'Protocollo' }, { key: 'field:sender', label: 'Mittente' }, { key: 'field:receipt', label: 'Esito consegna' }],
  'Protocollo Ingresso': [{ key: 'field:protocol', label: 'N. protocollo' }, { key: 'field:sender', label: 'Mittente' }, { key: 'field:received', label: 'Data ricezione' }],
  'Protocollo Interno': [{ key: 'field:office', label: 'Ufficio' }, { key: 'field:owner', label: 'Responsabile' }, { key: 'field:classification', label: 'Classificazione' }],
  'Protocollo Uscita': [{ key: 'field:protocol', label: 'N. protocollo' }, { key: 'field:recipient', label: 'Destinatario' }, { key: 'field:sent', label: 'Data invio' }],
};
const allColumnKeys = ['id', 'description', 'project', 'kind', 'document', 'linked', 'modified', ...Object.values(entityFields).flatMap(fields => fields.map(field => field.key))];
const initialRows: RecordRow[] = [
  { id: 'PRJ_000152', entity: 'Acquisti', description: 'Determina 30/2026 – Affidamento del servizio di supporto alla rendicontazione', project: 'EUT-2026-007', kind: 'FILE', document: 'Determina 30/2026 – Affidamento del servizio di supporto alla rendicontazione', linked: 'Comunicazione Alfa Consulting', modified: 'Oggi, 10:42', fields: { 'field:procedure': 'Affidamento diretto', 'field:cig': 'B43F7C218A', 'field:amount': '€ 38.400,00' } },
  { id: 'CON_000084', entity: 'Convenzione', description: 'Convenzione per servizi di accompagnamento tecnico', project: 'EUT-2026-004', kind: 'DOCUMENTO', document: 'Convenzione quadro · versione 3', linked: 'Ufficio Programmazione', modified: 'Ieri, 16:18', fields: { 'field:contractor': 'Alfa Consulting S.r.l.', 'field:validity': '01/03/26 – 28/02/27', 'field:state': 'In esecuzione' } },
  { id: 'PEO_000391', entity: 'Mail (PEO)', description: 'Invio documentazione integrativa – progetto EUT-2026-007', project: 'EUT-2026-007', kind: 'EMAIL', document: 'Invio documentazione integrativa', linked: 'PRJ_000152', modified: '12 giu 2026, 14:06', fields: { 'field:sender': 'Luca Verdi', 'field:recipient': 'Alfa Consulting', 'field:sent': '12/06/2026 14:06' } },
  { id: 'OFF_000027', entity: 'Offerta Progettuale', description: 'Piano operativo per il supporto alla rendicontazione', project: 'EUT-2026-007', kind: 'FILE', document: 'Offerta tecnica · revisione 2', linked: 'PRJ_000152', modified: '11 giu 2026, 09:27', fields: { 'field:supplier': 'Alfa Consulting S.r.l.', 'field:amount': '€ 38.400,00', 'field:version': 'Revisione 2' } },
  { id: 'PEC_000103', entity: 'PEC', description: 'Trasmissione esito istruttoria', project: 'EUT-2026-002', kind: 'PEC', document: 'Esito istruttoria · ricevuta completa', linked: 'Protocollo Uscita 2026/488', modified: '10 giu 2026, 17:32', fields: { 'field:protocol': '2026/488', 'field:sender': 'Ufficio EUTALIA', 'field:receipt': 'Consegna completata' } },
  { id: 'PRO_000488', entity: 'Protocollo Ingresso', description: 'Richiesta di proroga dei termini di progetto', project: 'EUT-2026-009', kind: 'PROTOCOLLO', document: 'Richiesta proroga · ricevuta il 10/06', linked: 'Comune di Lucca', modified: '10 giu 2026, 11:08', fields: { 'field:protocol': '2026/000488', 'field:sender': 'Comune di Lucca', 'field:received': '10/06/2026' } },
  { id: 'PRI_000221', entity: 'Protocollo Interno', description: 'Nota interna per verifica amministrativa', project: 'EUT-2026-004', kind: 'NOTA', document: 'Nota interna · fascicolo convenzione', linked: 'CON_000084', modified: '9 giu 2026, 15:55', fields: { 'field:office': 'Area Programmazione', 'field:owner': 'Luca Verdi', 'field:classification': 'Riservato ufficio' } },
  { id: 'PRU_000119', entity: 'Protocollo Uscita', description: 'Comunicazione di avvio del procedimento', project: 'EUT-2026-009', kind: 'PROTOCOLLO', document: 'Avvio procedimento · invio PEC', linked: 'PEC_000103', modified: '8 giu 2026, 12:20', fields: { 'field:protocol': '2026/000119', 'field:recipient': 'Comune di Lucca', 'field:sent': '08/06/2026' } },
];
const initialWorkflows: RecordRow[] = [
  { ...initialRows[0], description: 'Verificare la documentazione di spesa e completare il controllo formale', status: 'Aperto', owner: 'Luca Verdi', modified: 'In carico · oggi 09:18' },
  { ...initialRows[1], description: 'Validare la versione aggiornata della convenzione', status: 'Aperto', owner: 'Luca Verdi', modified: 'In carico · ieri 15:42' },
  { ...initialRows[5], description: 'Istruttoria sulla richiesta di proroga', status: 'Aperto', owner: 'Luca Verdi', modified: 'In carico · 10 giu 11:21' },
  { ...initialRows[3], description: 'Approvare l’offerta tecnica revisionata', status: 'Chiuso', owner: 'Luca Verdi', modified: 'Completato · 11 giu 10:07' },
  { ...initialRows[6], description: 'Conclusa la verifica amministrativa', status: 'Chiuso', owner: 'Luca Verdi', modified: 'Completato · 9 giu 16:20' },
];
const iconPaths: Record<string, string> = {
  home: 'M3 10.8 12 4l9 6.8M5.5 9.5V20h13V9.5M9 20v-6h6v6',
  search: 'm20 20-4.5-4.5M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 0 1 15 0Z',
  bell: 'M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4',
  settings: 'M12 8.5a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7Zm0-6v2m0 15v2m9-9h-2M5 12H3m15.36-6.36-1.42 1.42M7.06 16.94l-1.42 1.42m12.72 0-1.42-1.42M7.06 7.06 5.64 5.64',
  clock: 'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Zm0-16v6l4 2',
  inbox: 'M4 4h16v16H4zM4 13h4l2 3h4l2-3h4',
  star: 'm12 3 2.8 5.7 6.2.9-4.5 4.4 1.1 6.2-5.6-3-5.6 3 1.1-6.2L3 9.6l6.2-.9L12 3Z',
  plus: 'M12 5v14M5 12h14',
  columns: 'M4 5h16M4 12h16M4 19h16M9 5v14M15 5v14',
  download: 'M12 3v12m-5-5 5 5 5-5M4 20h16',
  chevron: 'm7 10 5 5 5-5',
  arrow: 'M5 12h14m-6-6 6 6-6 6',
  more: 'M5 12h.01M12 12h.01M19 12h.01',
  close: 'm6 6 12 12M18 6 6 18',
  file: 'M6 3h8l5 5v13H6zM14 3v5h5M9 13h6M9 17h6',
  check: 'm5 12 4 4L19 6',
  calendar: 'M4 5h16v15H4zM8 3v4m8-4v4M4 10h16',
};
function Icon({ name, size = 16, filled = false }: { name: string; size?: number; filled?: boolean }) {
  return <svg aria-hidden="true" width={size} height={size} viewBox="0 0 24 24" fill={filled ? 'currentColor' : 'none'} stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"><path d={iconPaths[name] || iconPaths.file} /></svg>;
}

export function Home() {
  const [page, setPage] = useState<'home' | 'search'>('home');
  const [recentRows, setRecentRows] = useState(initialRows);
  const [activeEntity, setActiveEntity] = useState(entities[0]);
  const [workflowTab, setWorkflowTab] = useState<'Aperto' | 'Chiuso'>('Aperto');
  const [favorites, setFavorites] = useState<string[]>(['CON_000084', 'PEC_000103']);
  const [query, setQuery] = useState('');
  const [menu, setMenu] = useState<'settings' | 'notifications' | 'profile' | 'columns' | null>(null);
  const [dialog, setDialog] = useState<'new' | 'detail' | null>(null);
  const [selected, setSelected] = useState<RecordRow | null>(null);
  const [notice, setNotice] = useState('');
  const [tableFilters, setTableFilters] = useState<Record<string, string>>({});
  const [visibleColumns, setVisibleColumns] = useState(allColumnKeys);
  const [newTitle, setNewTitle] = useState('');
  const [newEntity, setNewEntity] = useState(entities[0]);

  const recentForEntity = useMemo(() => recentRows.filter(row => row.entity === activeEntity && (!query || `${row.id} ${row.description} ${row.project} ${row.document}`.toLowerCase().includes(query.toLowerCase()))), [recentRows, activeEntity, query]);
  const workflowRows = initialWorkflows.filter(row => row.status === workflowTab);
  const favoriteRows = recentRows.filter(row => favorites.includes(row.id));
  const entityCounts = useMemo(() => Object.fromEntries(entities.map(entity => [entity, recentRows.filter(row => row.entity === entity).length])), [recentRows]);

  const toggleFavorite = (id: string) => setFavorites(current => current.includes(id) ? current.filter(item => item !== id) : [...current, id]);
  const openDetail = (row: RecordRow) => { setSelected(row); setDialog('detail'); };
  const exportCsv = (rows: RecordRow[], name: string) => {
    const body = ['ID,Entità,Descrizione,Progetto,Tipo,Documento,Collegamento,Modificato', ...rows.map(row => [row.id,row.entity,row.description,row.project,row.kind,row.document,row.linked,row.modified].map(value => `"${String(value).replaceAll('"','""')}"`).join(','))].join('\n');
    const url = URL.createObjectURL(new Blob([body], { type: 'text/csv;charset=utf-8' }));
    const anchor = document.createElement('a'); anchor.href = url; anchor.download = `${name}.csv`; anchor.click(); URL.revokeObjectURL(url);
    setNotice(`Esportazione ${name} avviata`); window.setTimeout(() => setNotice(''), 2600);
  };
  const addRecord = (event: FormEvent) => {
    event.preventDefault();
    if (!newTitle.trim()) return;
    const row: RecordRow = { id: `DOC_${String(Date.now()).slice(-6)}`, entity: newEntity, description: newTitle.trim(), project: 'EUT-2026-007', kind: 'DOCUMENTO', document: newTitle.trim(), linked: 'Nuova istanza', modified: 'Adesso' };
    setRecentRows(rows => [row, ...rows]); setActiveEntity(newEntity); setQuery(''); setDialog(null); setNewTitle(''); setNotice('Istanza creata nella proposta'); window.setTimeout(() => setNotice(''), 2600);
  };
  const searchPage = () => {
    setPage('search'); setMenu(null); setNotice('');
  };

  const table = (rows: RecordRow[], section: 'recent' | 'workflow' | 'favorites') => {
    const baseCols = [
      { key: 'id', label: 'ID proprio' }, { key: 'description', label: 'Descrizione' }, { key: 'project', label: 'Progetto' },
      { key: 'kind', label: 'Tipo di elemento' }, { key: 'document', label: 'Nome del documento' }, { key: 'linked', label: 'Comunicazione collegata' }, { key: 'modified', label: section === 'workflow' ? 'Ultima attività' : 'Modificato il' },
    ];
    const colDefs = [...baseCols, ...(section === 'recent' ? entityFields[activeEntity] || [] : [])];
    const cellValue = (row: RecordRow, key: string) => {
      if (key.startsWith('field:')) return row.fields?.[key] || '—';
      if (key === 'id') return row.id;
      if (key === 'description') return <><button onClick={() => openDetail(row)}>{row.description}</button><small>{row.linked}</small></>;
      if (key === 'project') return row.project;
      if (key === 'kind') return row.kind;
      if (key === 'document') return row.document;
      if (key === 'linked') return row.linked;
      return row.modified;
    };
    const shownCols = colDefs.filter(col => visibleColumns.includes(col.key));
    const filteredRows = rows.filter(row => shownCols.every(col => {
      const value = col.key.startsWith('field:') ? row.fields?.[col.key] : col.key === 'id' ? row.id : col.key === 'description' ? row.description : col.key === 'project' ? row.project : col.key === 'kind' ? row.kind : col.key === 'document' ? row.document : col.key === 'linked' ? row.linked : row.modified;
      const filter = tableFilters[`${section}:${col.key}`]?.trim().toLowerCase();
      return !filter || String(value || '').toLowerCase().includes(filter);
    }));
    if (!filteredRows.length) return <div className="dh-empty"><span className="dh-empty__icon"><Icon name={section === 'favorites' ? 'star' : 'file'} size={19} /></span><strong>{section === 'favorites' ? 'Nessun preferito, per ora' : 'Nessuna istanza trovata'}</strong><span>{section === 'favorites' ? 'Usa la stella in una riga per salvarla qui.' : 'Prova un’altra entità o modifica la ricerca.'}</span></div>;
    return <div className="dh-table-scroll"><table className="dh-table"><thead><tr><th className="dh-star-col"></th>{shownCols.map(col => <th key={col.key}>{col.label}<span className="dh-sort">⌃</span></th>)}{section === 'workflow' && <th>Stato</th>}<th className="dh-actions-col">Azioni</th></tr><tr className="dh-filter-row"><th></th>{shownCols.map(col => <th key={col.key}><input aria-label={`Filtra ${col.label}`} placeholder="Filtra…" value={tableFilters[`${section}:${col.key}`] || ''} onChange={e => setTableFilters(filters => ({ ...filters, [`${section}:${col.key}`]: e.target.value }))} /></th>)}{section === 'workflow' && <th></th>}<th></th></tr></thead><tbody>{filteredRows.map(row => <tr key={`${section}-${row.id}`}>
      <td className="dh-star-col"><button className={`dh-icon-btn dh-star ${favorites.includes(row.id) ? 'is-saved' : ''}`} aria-label={favorites.includes(row.id) ? 'Rimuovi dai preferiti' : 'Aggiungi ai preferiti'} onClick={() => toggleFavorite(row.id)}><Icon name="star" size={16} filled={favorites.includes(row.id)} /></button></td>
      {colDefs.filter(col => visibleColumns.includes(col.key)).map(col => <td key={col.key} className={col.key === 'id' ? 'dh-mono' : col.key === 'description' ? 'dh-desc' : col.key === 'document' ? 'dh-doc-name' : col.key === 'modified' ? 'dh-muted' : ''}>{cellValue(row, col.key)}</td>)}
      {section === 'workflow' && <td><span className={`dh-status ${row.status === 'Aperto' ? 'is-open' : 'is-closed'}`}>{row.status}</span></td>}
      <td><button className="dh-link-btn" onClick={() => openDetail(row)}>Apri <Icon name="arrow" size={13} /></button></td>
    </tr>)}</tbody></table></div>;
  };

  const sectionTools = (rows: RecordRow[], label: string) => <div className="dh-tools"><button className="dh-btn dh-btn--small" onClick={() => setMenu(menu === 'columns' ? null : 'columns')}><Icon name="columns" size={14} /> Colonne <Icon name="chevron" size={12} /></button><button className="dh-btn dh-btn--small" onClick={() => exportCsv(rows, label.toLowerCase().replaceAll(' ', '-'))}><Icon name="download" size={14} /> Esporta <Icon name="chevron" size={12} /></button></div>;

  return <div className="dh-app">
    <header className="dh-header">
      <a className="dh-brand" href="#home" onClick={e => { e.preventDefault(); setPage('home'); }} aria-label="Eutalia Documentale"><img src="/__mockup/images/eutalia-login-logo.svg" alt="Eutalia" /><span className="dh-brand__product">Documentale</span></a>
      <nav className="dh-primary-nav" aria-label="Navigazione principale">
        <button className={page === 'home' ? 'is-active' : ''} onClick={() => setPage('home')}>Home</button>
        <button className={page === 'search' ? 'is-active' : ''} onClick={searchPage}>Ricerca</button>
      </nav>
      <div className="dh-header__right">
        <button className={`dh-header-icon ${menu === 'settings' ? 'is-active' : ''}`} aria-label="Configura" title="Configura" onClick={() => setMenu(menu === 'settings' ? null : 'settings')}><Icon name="settings" size={19} /></button>
        <button className={`dh-header-icon dh-notification ${menu === 'notifications' ? 'is-active' : ''}`} aria-label="Notifiche" title="Notifiche" onClick={() => setMenu(menu === 'notifications' ? null : 'notifications')}><Icon name="bell" size={19} /><i>2</i></button>
        <button className="dh-user" onClick={() => setMenu(menu === 'profile' ? null : 'profile')} aria-label="Menu utente"><span>Luca Verdi <small>Operatore del Documentale</small></span><b>LV</b></button>
      </div>
      {menu && menu !== 'columns' && <div className="dh-popover">
        {menu === 'settings' && <><strong>Configurazione</strong><button onClick={() => { setNotice('Preferenze personali'); setMenu(null); }}>Preferenze personali</button><button onClick={() => { setNotice('Gestione notifiche'); setMenu(null); }}>Impostazioni notifiche</button><button onClick={() => { setNotice('Guida del Documentale'); setMenu(null); }}>Guida e supporto</button></>}
        {menu === 'notifications' && <><strong>Notifiche recenti</strong><p><i className="dh-dot" /> Nuova attività assegnata · 09:18</p><p><i className="dh-dot" /> Documento aggiornato · ieri</p><button onClick={() => setMenu(null)}>Segna tutte come lette</button></>}
        {menu === 'profile' && <><strong>Luca Verdi</strong><span className="dh-popover__note">Operatore del Documentale</span><button onClick={() => { setNotice('Profilo utente'); setMenu(null); }}>Il mio profilo</button><button onClick={() => { setNotice('Sessione locale demo'); setMenu(null); }}>Esci</button></>}
      </div>}
    </header>

    <div className="dh-crumb"><span><Icon name="home" size={13} /> {page === 'home' ? 'Home' : 'Ricerca'}</span>{page === 'home' && <span className="dh-crumb__context">Area di lavoro</span>}</div>

    {page === 'home' ? <main className="dh-main">
      <div className="dh-home-head">
        <div><h1>Buongiorno, Luca</h1><p>Riprendi il lavoro, cerca tra le istanze o creane una nuova</p></div>
        <div className="dh-home-actions"><form className="dh-quick-search" onSubmit={e => { e.preventDefault(); setPage('search'); }}><input placeholder="Testo libero, almeno 3 caratteri" value={query} onChange={e => setQuery(e.target.value)} aria-label="Ricerca rapida" /><button className="dh-btn" type="submit"><Icon name="search" size={15} /> Cerca</button></form><button className="dh-btn dh-btn--primary" onClick={() => setDialog('new')}><Icon name="plus" size={16} /> Nuovo</button></div>
      </div>

      <section className="dh-card">
        <div className="dh-card-head"><h2><Icon name="clock" size={15} /> Modificati di recente da me</h2><span className="dh-period"><Icon name="calendar" size={13} /> Ultimi 30 giorni</span></div>
        <div className="dh-tabs" role="tablist" aria-label="Entità modificate di recente">{entities.map(entity => <button key={entity} className={activeEntity === entity ? 'is-active' : ''} onClick={() => { setActiveEntity(entity); setQuery(''); }} role="tab" aria-selected={activeEntity === entity}>{entity}<b>{entityCounts[entity]}</b></button>)}</div>
        <div className="dh-card-toolbar"><div className="dh-result-count">{recentForEntity.length} {recentForEntity.length === 1 ? 'istanza' : 'istanze'} · {activeEntity}</div>{sectionTools(recentForEntity, `Recenti ${activeEntity}`)}</div>
        {menu === 'columns' && <div className="dh-column-menu">{[['id','ID proprio'],['description','Descrizione'],['project','Progetto'],['kind','Tipo di elemento'],['document','Nome del documento'],['linked','Comunicazione collegata'],['modified','Modificato il'], ...(entityFields[activeEntity] || []).map(field => [field.key, field.label])].map(([key,label]) => <label key={key}><input type="checkbox" checked={visibleColumns.includes(key)} onChange={() => setVisibleColumns(list => list.includes(key) ? list.filter(col => col !== key) : [...list,key])} />{label}</label>)}</div>}
        {table(recentForEntity, 'recent')}
        <div className="dh-card-foot"><span>1–{recentForEntity.length} di {recentForEntity.length} righe</span><label>Righe per pagina <select defaultValue="20"><option>10</option><option>20</option><option>50</option></select></label><div className="dh-pagination"><button disabled aria-label="Pagina precedente">‹</button><b>1</b><button disabled aria-label="Pagina successiva">›</button></div></div>
      </section>

      <section className="dh-card dh-workflow-card">
        <div className="dh-card-head"><h2><Icon name="inbox" size={15} /> Workflow</h2><span className="dh-section-hint">Attività assegnate a te e visibili secondo i tuoi permessi</span></div>
        <div className="dh-tabs dh-tabs--workflow" role="tablist" aria-label="Stato workflow">{(['Aperto','Chiuso'] as const).map(tab => <button key={tab} className={workflowTab === tab ? 'is-active' : ''} onClick={() => setWorkflowTab(tab)} role="tab" aria-selected={workflowTab === tab}>{tab === 'Aperto' ? 'In carico · aperti' : 'Completati · chiusi'}<b>{initialWorkflows.filter(row => row.status === tab).length}</b></button>)}</div>
        <div className="dh-card-toolbar"><div className="dh-result-count">Workflow {workflowTab.toLowerCase()} · {workflowRows.length} istanze</div>{sectionTools(workflowRows, `Workflow ${workflowTab}`)}</div>
        {table(workflowRows, 'workflow')}
        <div className="dh-card-foot"><span>1–{workflowRows.length} di {workflowRows.length} attività visibili</span><div className="dh-pagination"><button disabled aria-label="Pagina precedente">‹</button><b>1</b><button disabled aria-label="Pagina successiva">›</button></div></div>
      </section>

      <section className="dh-card dh-fav-card">
        <div className="dh-card-head"><h2><Icon name="star" size={15} filled /> Preferiti</h2><span className="dh-section-hint">Istanze che hai salvato</span></div>
        <div className="dh-card-toolbar"><div className="dh-result-count">{favoriteRows.length} {favoriteRows.length === 1 ? 'istanza preferita' : 'istanze preferite'}</div>{sectionTools(favoriteRows, 'Preferiti')}</div>
        {table(favoriteRows, 'favorites')}
        <div className="dh-card-foot"><span>1–{favoriteRows.length} di {favoriteRows.length} preferiti</span><div className="dh-pagination"><button disabled aria-label="Pagina precedente">‹</button><b>1</b><button disabled aria-label="Pagina successiva">›</button></div></div>
      </section>
    </main> : <main className="dh-main dh-search-view"><div className="dh-home-head"><div><h1>Ricerca</h1><p>Cerca tra le istanze che puoi consultare</p></div><button className="dh-btn" onClick={() => setPage('home')}><Icon name="home" size={15} /> Torna alla Home</button></div><section className="dh-card dh-search-card"><h2><Icon name="search" size={16} /> Cerca nelle istanze</h2><form onSubmit={e => { e.preventDefault(); setNotice(query.length >= 3 ? `Ricerca aggiornata per “${query}”` : 'Inserisci almeno 3 caratteri'); window.setTimeout(() => setNotice(''), 2600); }}><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Parole nel testo, ID o progetto"/><button className="dh-btn dh-btn--primary" type="submit"><Icon name="search" size={15}/> Cerca</button></form><div className="dh-search-note">La schermata di ricerca completa verrà definita nel passaggio successivo. In questa proposta puoi già provare la ricerca rapida sulla lista recenti.</div></section></main>}

    <footer className="dh-footer"><span>Documentale · EUTALIA</span><span>Ambiente di progettazione · Dati dimostrativi</span></footer>

    {notice && <div className="dh-toast" role="status"><Icon name="check" size={15}/>{notice}<button aria-label="Chiudi notifica" onClick={() => setNotice('')}><Icon name="close" size={13}/></button></div>}

    {dialog && <div className="dh-modal-backdrop" role="presentation" onClick={() => setDialog(null)}><section className="dh-modal" role="dialog" aria-modal="true" aria-labelledby="dh-dialog-title" onClick={e => e.stopPropagation()}><header><div><span className="dh-modal-kicker">{dialog === 'new' ? 'NUOVA ISTANZA' : selected?.entity}</span><h2 id="dh-dialog-title">{dialog === 'new' ? 'Crea una nuova istanza' : selected?.description}</h2></div><button className="dh-icon-btn" aria-label="Chiudi" onClick={() => setDialog(null)}><Icon name="close"/></button></header>{dialog === 'new' ? <form onSubmit={addRecord} className="dh-modal-form"><label>Entità<select value={newEntity} onChange={e => setNewEntity(e.target.value)}>{entities.map(entity => <option key={entity}>{entity}</option>)}</select></label><label>Descrizione<input autoFocus value={newTitle} onChange={e => setNewTitle(e.target.value)} placeholder="Descrivi la nuova istanza" required /></label><label>Progetto<select defaultValue="EUT-2026-007"><option>EUT-2026-007</option><option>EUT-2026-004</option><option>EUT-2026-009</option></select></label><div className="dh-modal-actions"><button className="dh-btn" type="button" onClick={() => setDialog(null)}>Annulla</button><button className="dh-btn dh-btn--primary" type="submit"><Icon name="plus" size={15}/> Crea istanza</button></div></form> : <div className="dh-detail-body"><div className="dh-detail-id">{selected?.id}<span className="dh-status is-open">{selected?.status || 'Modificato'}</span></div><dl><div><dt>Entità</dt><dd>{selected?.entity}</dd></div><div><dt>Progetto</dt><dd>{selected?.project}</dd></div><div><dt>Tipo elemento</dt><dd>{selected?.kind}</dd></div><div><dt>Nome documento</dt><dd>{selected?.document}</dd></div><div><dt>Collegamento</dt><dd>{selected?.linked}</dd></div><div><dt>Ultima attività</dt><dd>{selected?.modified}</dd></div></dl><div className="dh-modal-actions"><button className={`dh-btn ${favorites.includes(selected?.id || '') ? 'dh-btn--saved' : ''}`} onClick={() => selected && toggleFavorite(selected.id)}><Icon name="star" size={15} filled={favorites.includes(selected?.id || '')}/>{favorites.includes(selected?.id || '') ? 'Rimuovi dai preferiti' : 'Aggiungi ai preferiti'}</button><button className="dh-btn dh-btn--primary" onClick={() => { setDialog(null); setNotice('Apertura scheda istanza nella proposta'); window.setTimeout(() => setNotice(''), 2400); }}>Apri scheda <Icon name="arrow" size={14}/></button></div></div>}</section></div>}
  </div>;
}

export default Home;
