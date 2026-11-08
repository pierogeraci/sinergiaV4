import {useState} from 'react';
import {ArrowRight, Blocks, ChevronDown, CircleHelp, Command, KeyRound, Menu, Network, Search, SlidersHorizontal, Users, Workflow, X} from 'lucide-react';
import brand from './assets/sinergia-wordmark.svg';
import './indice.css';

const links=[
 {name:'Gestione entità',group:'STRUTTURA',desc:'Entità e dati di sistema',icon:Blocks,code:'01'},
 {name:'Gestione organigramma',group:'STRUTTURA',desc:'Gruppi, ruoli e gerarchie',icon:Network,code:'02'},
 {name:'Gestione utenti',group:'ACCESSI',desc:'Utenti e profili attivi',icon:Users,code:'03'},
 {name:'Definizione ruoli applicativi',group:'ACCESSI',desc:'Ruoli e autorizzazioni',icon:KeyRound,code:'04'},
 {name:'Gestione regole',group:'AUTOMAZIONE',desc:'Regole e condizioni',icon:SlidersHorizontal,code:'05'},
 {name:'Gestione workflow',group:'AUTOMAZIONE',desc:'Progettazione grafica BPMN',icon:Workflow,code:'06'}
];
export function Indice(){
 const [term,setTerm]=useState('');const [selected,setSelected]=useState<string|null>(null);const [open,setOpen]=useState(false);
 const shown=links.filter(l=>`${l.name} ${l.desc}`.toLowerCase().includes(term.toLowerCase()));
 const groups=[...new Set(shown.map(l=>l.group))];
 return <div className="index-home"><header className="ih-head"><button aria-label={open?'Chiudi navigazione':'Apri navigazione'} onClick={()=>setOpen(!open)}>{open?<X/>:<Menu/>}</button><img src={brand} alt="Sinergia"/><span className="ih-line"/><span className="ih-current">Area amministrativa</span><span className="ih-grow"/><button className="ih-help" onClick={()=>setSelected('Supporto')}>Supporto <CircleHelp size={16}/></button><button className="ih-person" aria-label="Profilo amministratore">AG</button></header>
 {open&&<nav className="ih-nav">{links.map(l=><button key={l.code} onClick={()=>{setSelected(l.name);setOpen(false)}}>{l.name}<ArrowRight size={14}/></button>)}</nav>}
 <main className="ih-content"><div className="ih-breadcrumb">AMMINISTRAZIONE <span>/</span> HOME</div><div className="ih-title"><div><h1>Pannello di amministrazione</h1><p>Da qui puoi accedere alle principali configurazioni.</p></div><div className="ih-stamp">SINERGIA<br/><b>ADMIN</b></div></div>
 <div className="ih-search"><Search size={18}/><input value={term} onChange={e=>setTerm(e.target.value)} placeholder="Cerca per nome o funzione…" aria-label="Cerca tra le aree"/><kbd><Command size={11}/> K</kbd></div>
 <div className="ih-results">{shown.length} {shown.length===1?'area disponibile':'aree disponibili'}</div>
 <div className="ih-sections">{groups.map(group=><section key={group} className="ih-section"><div className="ih-section-head"><span>{group}</span><ChevronDown size={15}/></div>{shown.filter(l=>l.group===group).map(link=>{const Icon=link.icon;return <button className="ih-link" key={link.code} onClick={()=>setSelected(link.name)}><span className="ih-code">{link.code}</span><span className="ih-link-icon"><Icon size={18}/></span><span className="ih-link-copy"><strong>{link.name}</strong><small>{link.desc}</small></span><ArrowRight size={16} className="ih-go"/></button>})}</section>)}</div>
 <aside className="ih-guidance"><span className="ih-guidance-icon"><Workflow size={18}/></span><div><strong>Processi BPMN</strong><p>Crea o modifica i processi da <b>Gestione workflow</b>. Per associare un processo pubblicato, apri invece la configurazione dell’entità.</p></div><span className="ih-guidance-label">DUE PASSAGGI DISTINTI</span></aside>
 <footer><span>Sinergia Admin</span><span>Ambiente di configurazione</span></footer></main>
 {selected&&<div className="ih-overlay" onClick={()=>setSelected(null)}><section className="ih-dialog" role="dialog" aria-modal="true" aria-label={selected} onClick={e=>e.stopPropagation()}><button className="ih-x" aria-label="Chiudi" onClick={()=>setSelected(null)}><X/></button><small>ANTEPRIMA DI NAVIGAZIONE</small><h2>{selected}</h2><p>Questa destinazione è mostrata come collegamento della proposta. L’anteprima non invia né salva modifiche.</p><button className="ih-return" onClick={()=>setSelected(null)}>Torna al pannello <ArrowRight size={15}/></button></section></div>}</div>
}
