import { useEffect, useState, type FormEvent } from 'react';
import {
  ArrowRight,
  Boxes,
  Building2,
  Check,
  ChevronRight,
  CircleHelp,
  FilePlus2,
  GitBranch,
  KeyRound,
  Menu,
  Network,
  Plus,
  Search,
  Settings2,
  ShieldCheck,
  UsersRound,
  Workflow,
  X,
} from 'lucide-react';
import sinergiaWordmark from './assets/sinergia-wordmark.svg';
import './_administration.css';

type Destination = {
  title: string;
  description: string;
  icon: typeof Boxes;
  detail: string;
};

const destinations: Destination[] = [
  {
    title: 'Gestione entità',
    description: 'Configura le entità e i relativi elementi.',
    icon: Boxes,
    detail:
      'Crea e modifica le entità gestite dal sistema, definendo campi, relazioni e impostazioni associate. L’associazione di un workflow pubblicato a un’entità si configura qui.',
  },
  {
    title: 'Gestione regole',
    description: 'Definisci comportamenti e condizioni.',
    icon: Settings2,
    detail:
      'Crea regole per gestire comportamenti personalizzati, automatizzare processi e collegarle alle entità del sistema.',
  },
  {
    title: 'Gestione organigramma',
    description: 'Organizza gruppi, ruoli e profili.',
    icon: Network,
    detail:
      'Modella la struttura gerarchica del sistema con gruppi, ruoli e profili applicativi per definire i permessi degli utenti.',
  },
  {
    title: 'Gestione utenti',
    description: 'Consulta e configura gli utenti.',
    icon: UsersRound,
    detail:
      'Accedi alla gestione degli utenti e alle informazioni necessarie per assegnare i profili previsti dall’organizzazione.',
  },
  {
    title: 'Definizione ruoli applicativi',
    description: 'Configura i profili di accesso.',
    icon: KeyRound,
    detail:
      'Definisci i ruoli applicativi e le relative autorizzazioni, in coerenza con la struttura organizzativa.',
  },
];

export function Administration() {
  const [panel, setPanel] = useState<'workflow' | 'new' | 'destination' | null>(null);
  const [selected, setSelected] = useState<Destination>(destinations[0]);
  const [menuOpen, setMenuOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [processName, setProcessName] = useState('');
  const [processDescription, setProcessDescription] = useState('');
  const [formMessage, setFormMessage] = useState('');

  useEffect(() => {
    if (!panel) return;
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setPanel(null);
    };
    window.addEventListener('keydown', closeOnEscape);
    return () => window.removeEventListener('keydown', closeOnEscape);
  }, [panel]);

  const openDestination = (item: Destination) => {
    setSelected(item);
    setPanel('destination');
  };

  const submitLocalForm = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!processName.trim()) {
      setFormMessage('Inserisci un nome per il processo.');
      return;
    }
    setFormMessage(`Anteprima locale pronta: “${processName.trim()}”. Nessun dato è stato salvato o pubblicato.`);
  };

  return (
    <div className="sinergia-admin-proposal">
      <header className="sa-topbar">
        <div className="sa-brand-cluster">
          <button
            className="sa-icon-button"
            type="button"
            aria-label={menuOpen ? 'Chiudi menu' : 'Apri menu'}
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen((value) => !value)}
          >
            <Menu size={19} />
          </button>
          <button className="sa-brand" type="button" aria-label="Sinergia, pagina iniziale" onClick={() => setPanel(null)}>
            <img src={sinergiaWordmark} alt="Sinergia" />
          </button>
          <span className="sa-topbar-divider" />
          <span className="sa-product-label">Amministrazione</span>
        </div>
        <div className="sa-topbar-actions">
          <button type="button" className="sa-help-button" onClick={() => openDestination({
            title: 'Informazioni',
            description: 'Supporto e riferimenti',
            icon: CircleHelp,
            detail: 'Questa è una proposta di interfaccia. Le azioni mostrate aprono anteprime locali e non comunicano con servizi o API.',
          })}>
            <CircleHelp size={17} /><span>Supporto</span>
          </button>
          <div className="sa-profile-wrap">
            <button className="sa-avatar" type="button" aria-label="Apri menu profilo" aria-expanded={profileOpen} onClick={() => setProfileOpen((v) => !v)}>A</button>
            {profileOpen && <div className="sa-profile-menu"><strong>Amministratore</strong><span>Profilo di anteprima</span><button type="button" onClick={() => setProfileOpen(false)}>Chiudi menu</button></div>}
          </div>
        </div>
      </header>

      {menuOpen && (
        <div className="sa-menu-popover" role="region" aria-label="Menu di navigazione">
          <span className="sa-eyebrow">Navigazione</span>
          <button type="button" onClick={() => { setMenuOpen(false); setPanel(null); }}>Home amministrazione <ChevronRight size={15} /></button>
          <button type="button" onClick={() => { setMenuOpen(false); setPanel('workflow'); }}>Processi BPMN <ChevronRight size={15} /></button>
        </div>
      )}

      <div className="sa-app-frame">
        <aside className="sa-sidebar" aria-label="Sezioni amministrazione">
          <div className="sa-sidebar-caption">CONFIGURAZIONE</div>
          <button className="sa-side-link sa-side-link--active" type="button" onClick={() => setPanel(null)}>
            <Building2 size={17} /> Panoramica
          </button>
          <div className="sa-side-rule" />
          {destinations.map((item) => {
            const Icon = item.icon;
            return <button key={item.title} className="sa-side-link" type="button" onClick={() => openDestination(item)}><Icon size={17} />{item.title}</button>;
          })}
          <div className="sa-sidebar-bottom">
            <span className="sa-sidebar-caption">PROCESSI</span>
            <button className="sa-side-link sa-side-link--workflow" type="button" onClick={() => setPanel('workflow')}><Workflow size={17} />Gestione workflow</button>
            <p>Progettazione grafica dei processi BPMN</p>
          </div>
        </aside>

        <main className="sa-main">
          <div className="sa-content">
            <div className="sa-breadcrumb"><span>Sinergia</span><ChevronRight size={13} /><strong>Amministrazione</strong></div>
            <div className="sa-page-heading">
              <div>
                <div className="sa-kicker">AREA DI CONFIGURAZIONE</div>
                <h1>Pannello di amministrazione</h1>
                <p>Gestisci struttura, accessi e comportamenti dell’applicativo da un unico spazio.</p>
              </div>
              <button className="sa-search-trigger" type="button" onClick={() => setMenuOpen(true)} aria-label="Apri navigazione rapida"><Search size={16} /><span>Vai a una sezione</span><kbd>⌘ K</kbd></button>
            </div>

            <section className="sa-workflow-panel" aria-labelledby="workflow-title">
              <div className="sa-workflow-copy">
                <div className="sa-workflow-mark"><GitBranch size={19} /></div>
                <div>
                  <div className="sa-feature-label"><span className="sa-feature-dot" /> PROGETTAZIONE PROCESSI</div>
                  <h2 id="workflow-title">Gestione workflow</h2>
                  <p>Crea e modifica i processi aziendali con l’editor grafico BPMN.</p>
                  <div className="sa-flow-chips" aria-label="Elementi della progettazione">
                    <span><span className="sa-chip-dot sa-chip-dot--start" />Avvio</span>
                    <span className="sa-chip-line" />
                    <span><span className="sa-chip-dot sa-chip-dot--task" />Attività</span>
                    <span className="sa-chip-line" />
                    <span><span className="sa-chip-diamond" />Decisione</span>
                    <span className="sa-chip-line" />
                    <span><span className="sa-chip-dot sa-chip-dot--end" />Fine</span>
                  </div>
                </div>
              </div>
              <div className="sa-workflow-actions">
                <button type="button" className="sa-button sa-button--light" onClick={() => setPanel('workflow')}><span>Apri processi BPMN</span><ArrowRight size={16} /></button>
                <button type="button" className="sa-button sa-button--outline" onClick={() => { setFormMessage(''); setProcessName(''); setProcessDescription(''); setPanel('new'); }}><Plus size={16} /><span>Nuovo processo</span></button>
              </div>
              <div className="sa-workflow-footnote"><ShieldCheck size={14} /><span>Per associare un workflow pubblicato a un’entità, vai in <button type="button" onClick={() => openDestination(destinations[0])}>Gestione entità</button>.</span></div>
            </section>

            <section className="sa-destinations" aria-labelledby="destinations-title">
              <div className="sa-section-heading">
                <div><div className="sa-kicker">IMPOSTAZIONI DEL SISTEMA</div><h2 id="destinations-title">Configurazione applicativa</h2></div>
                <span className="sa-section-note">5 aree di gestione</span>
              </div>
              <div className="sa-destination-list">
                {destinations.map((item, index) => {
                  const Icon = item.icon;
                  return (
                    <button key={item.title} type="button" className="sa-destination" onClick={() => openDestination(item)}>
                      <span className={`sa-destination-icon sa-tone-${index}`}><Icon size={18} /></span>
                      <span className="sa-destination-text"><strong>{item.title}</strong><span>{item.description}</span></span>
                      <ChevronRight className="sa-destination-chevron" size={17} />
                    </button>
                  );
                })}
              </div>
            </section>
            <div className="sa-footer-note"><span>Sinergia</span><span className="sa-footer-dot" />Area amministrativa</div>
          </div>
        </main>
      </div>

      {panel && (
        <div className="sa-panel-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setPanel(null); }}>
          <section className="sa-preview-panel" role="dialog" aria-modal="true" aria-labelledby="panel-title">
            <div className="sa-panel-topline"><span>PROPOSTA / ANTEPRIMA</span><button className="sa-icon-button" type="button" aria-label="Chiudi anteprima" onClick={() => setPanel(null)}><X size={18} /></button></div>
            {panel === 'workflow' && (
              <>
                <div className="sa-panel-heading"><span className="sa-panel-icon"><Workflow size={19} /></span><div><div className="sa-kicker">PROCESSI BPMN</div><h2 id="panel-title">Gestione workflow</h2></div></div>
                <p className="sa-panel-intro">Anteprima locale dell’area di progettazione grafica. Nessuna modifica viene inviata o salvata.</p>
                <div className="sa-bpmn-preview">
                  <div className="sa-bpmn-toolbar"><span><span className="sa-bpmn-file" />Nuovo processo</span><span className="sa-bpmn-toolbar-label">Editor BPMN · anteprima</span></div>
                  <div className="sa-canvas-grid">
                    <div className="sa-lane-label">Processo</div>
                    <div className="sa-flow-row">
                      <div className="sa-event sa-event--start" aria-label="Evento iniziale" />
                      <div className="sa-connector" />
                      <div className="sa-task">Avvio richiesta</div>
                      <div className="sa-connector" />
                      <div className="sa-gateway"><span /></div>
                      <div className="sa-connector" />
                      <div className="sa-task sa-task--accent">Verifica</div>
                      <div className="sa-connector" />
                      <div className="sa-event sa-event--end" aria-label="Evento finale" />
                    </div>
                    <div className="sa-flow-labels"><span>Inizio</span><span>Attività utente</span><span>Esito</span><span>Attività</span><span>Fine</span></div>
                  </div>
                  <div className="sa-bpmn-legend"><span><i className="sa-legend-event" />Evento</span><span><i className="sa-legend-task" />Attività</span><span><i className="sa-legend-gateway" />Gateway</span><span><i className="sa-legend-line" />Flusso</span></div>
                </div>
                <div className="sa-info-callout"><ShieldCheck size={16} /><p><strong>Associazione alle entità</strong><br />La scelta del workflow pubblicato da collegare a un’entità resta in <button type="button" onClick={() => openDestination(destinations[0])}>Gestione entità</button>.</p></div>
                <div className="sa-panel-actions"><button type="button" className="sa-button sa-button--primary" onClick={() => { setFormMessage(''); setProcessName(''); setProcessDescription(''); setPanel('new'); }}><FilePlus2 size={16} />Nuovo processo</button><button type="button" className="sa-button sa-button--quiet" onClick={() => setPanel(null)}>Chiudi</button></div>
              </>
            )}
            {panel === 'new' && (
              <>
                <div className="sa-panel-heading"><span className="sa-panel-icon"><FilePlus2 size={19} /></span><div><div className="sa-kicker">EDITOR BPMN · PROPOSTA</div><h2 id="panel-title">Nuovo processo</h2></div></div>
                <p className="sa-panel-intro">Imposta i dettagli iniziali per esplorare il flusso. Questa simulazione non salva né pubblica processi.</p>
                <form className="sa-process-form" onSubmit={submitLocalForm}>
                  <label htmlFor="sa-process-name">Nome del processo <span aria-hidden="true">*</span></label>
                  <input id="sa-process-name" value={processName} onChange={(e) => setProcessName(e.target.value)} placeholder="Es. Richiesta di autorizzazione" required autoFocus />
                  <label htmlFor="sa-process-description">Descrizione <small>Facoltativa</small></label>
                  <textarea id="sa-process-description" rows={3} value={processDescription} onChange={(e) => setProcessDescription(e.target.value)} placeholder="Descrivi lo scopo del processo" />
                  <div className="sa-form-hint"><Workflow size={15} /><span>Il disegno del processo prosegue nell’editor grafico BPMN.</span></div>
                  {formMessage && <div className={`sa-form-feedback ${processName.trim() ? 'sa-form-feedback--success' : ''}`} role="status">{processName.trim() && <Check size={16} />}{formMessage}</div>}
                  <div className="sa-panel-actions"><button type="submit" className="sa-button sa-button--primary">Continua anteprima <ArrowRight size={16} /></button><button type="button" className="sa-button sa-button--quiet" onClick={() => setPanel('workflow')}>Indietro</button></div>
                </form>
                <div className="sa-disclaimer">Solo anteprima locale · Nessun dato salvato o pubblicato</div>
              </>
            )}
            {panel === 'destination' && (
              <>
                <div className="sa-panel-heading"><span className="sa-panel-icon"><selected.icon size={19} /></span><div><div className="sa-kicker">AREA DI CONFIGURAZIONE</div><h2 id="panel-title">{selected.title}</h2></div></div>
                <p className="sa-panel-intro">{selected.detail}</p>
                <div className="sa-destination-preview">
                  <div className="sa-preview-row"><span className="sa-preview-row-icon"><selected.icon size={16} /></span><span><strong>{selected.title}</strong><small>Destinazione amministrativa</small></span><span className="sa-preview-badge">Anteprima</span></div>
                  <div className="sa-preview-description">Questa proposta apre un riepilogo descrittivo locale. I dati e le operazioni della sezione non sono collegati.</div>
                </div>
                {selected.title === 'Gestione entità' && <div className="sa-info-callout"><GitBranch size={16} /><p>Da qui si configura anche l’associazione di un workflow già pubblicato a un’entità.</p></div>}
                <div className="sa-panel-actions"><button type="button" className="sa-button sa-button--primary" onClick={() => setPanel(null)}>Torna all’amministrazione <ArrowRight size={16} /></button></div>
              </>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
