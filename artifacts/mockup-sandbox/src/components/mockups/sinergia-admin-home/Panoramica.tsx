import {useState} from 'react';
import type {CSSProperties} from 'react';
import {ArrowRight, Blocks, ChevronRight, CircleHelp, Command, GitBranch, KeyRound, Menu, Network, Search, ShieldCheck, SlidersHorizontal, Users, X} from 'lucide-react';
import brand from './assets/sinergia-wordmark.svg';
import './panoramica.css';

const areas = [
  {title:'Gestione entità', detail:'Configura le entità e i relativi elementi.', icon:Blocks, tint:'sage'},
  {title:'Gestione organigramma', detail:'Organizza gruppi, ruoli e profili.', icon:Network, tint:'lilac'},
  {title:'Gestione utenti', detail:'Consulta e configura gli utenti.', icon:Users, tint:'blue'},
  {title:'Definizione ruoli applicativi', detail:'Gestisci i profili di accesso.', icon:KeyRound, tint:'sand'},
  {title:'Gestione regole', detail:'Definisci comportamenti e condizioni.', icon:SlidersHorizontal, tint:'rose'},
  {title:'Gestione workflow', detail:'Crea e modifica processi grafici BPMN.', icon:GitBranch, tint:'mint'},
];

export function Panoramica() {
  const [active, setActive] = useState<string | null>(null);
  const [menu, setMenu] = useState(false);
  const [query, setQuery] = useState('');
  const filtered = areas.filter(item => item.title.toLocaleLowerCase('it').includes(query.toLocaleLowerCase('it')));
  return <div className="home-overview">
    <header className="ho-top">
      <button className="ho-menu" aria-label={menu?'Chiudi menu':'Apri menu'} onClick={()=>setMenu(!menu)}>{menu?<X/>:<Menu/>}</button>
      <img src={brand} alt="Sinergia" /><span className="ho-divider"/><span className="ho-crumb">Amministrazione</span>
      <div className="ho-spacer"/>
      <button className="ho-help" onClick={()=>setActive('Centro assistenza')}><CircleHelp size={17}/> Aiuto</button>
      <button className="ho-user" aria-label="Apri profilo" onClick={()=>setActive('Profilo amministratore')}>AG</button>
    </header>
    {menu&&<nav className="ho-flyout"><span>AMMINISTRAZIONE</span>{areas.map(a=><button key={a.title} onClick={()=>{setActive(a.title);setMenu(false)}}>{a.title}<ChevronRight size={15}/></button>)}</nav>}
    <main className="ho-main">
      <div className="ho-heading"><div><div className="ho-eyebrow"><span/> AMBIENTE DI LAVORO</div><h1>Pannello di amministrazione</h1><p>Le configurazioni di Sinergia, in un unico luogo.</p></div>
        <label className="ho-search"><Search size={17}/><input aria-label="Cerca una sezione" placeholder="Cerca una sezione" value={query} onChange={e=>setQuery(e.target.value)}/><kbd><Command size={11}/> K</kbd></label>
      </div>
      <div className="ho-meta"><span>CONFIGURAZIONE</span><span>{filtered.length} aree</span></div>
      <section className="ho-grid" aria-label="Aree di amministrazione">{filtered.map((area,i)=>{const Icon=area.icon;return <button key={area.title} className="ho-card" style={{'--delay':`${i*45}ms`} as CSSProperties} onClick={()=>setActive(area.title)}>
        <span className={`ho-icon ho-${area.tint}`}><Icon size={20}/></span><span className="ho-card-text"><strong>{area.title}</strong><small>{area.detail}</small></span><ArrowRight className="ho-arrow" size={17}/>
      </button>})}</section>
      {filtered.length===0&&<div className="ho-empty">Nessuna sezione corrisponde a «{query}».</div>}
      <footer className="ho-footer"><ShieldCheck size={15}/> Sinergia <span>·</span> Amministrazione</footer>
    </main>
    {active&&<div className="ho-scrim" onClick={()=>setActive(null)}><section className="ho-dialog" role="dialog" aria-modal="true" aria-label={active} onClick={e=>e.stopPropagation()}><button className="ho-close" aria-label="Chiudi" onClick={()=>setActive(null)}><X size={18}/></button><div className="ho-eyebrow">AREA AMMINISTRATIVA</div><h2>{active}</h2><p>Accesso dimostrativo della proposta grafica. Le operazioni restano nella pagina dedicata dell’Admin.</p><button className="ho-primary" onClick={()=>setActive(null)}>Torna al pannello <ArrowRight size={16}/></button></section></div>}
  </div>
}
