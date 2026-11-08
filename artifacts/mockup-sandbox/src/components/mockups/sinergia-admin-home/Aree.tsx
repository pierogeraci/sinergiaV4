import {useState} from 'react';
import {ArrowUpRight, Blocks, ChevronRight, CircleHelp, KeyRound, Menu, Network, Shield, SlidersHorizontal, Users, Workflow, X} from 'lucide-react';
import brand from './assets/sinergia-wordmark.svg';
import './aree.css';

type AreaIcon = typeof Blocks;
const groups:{title:string;number:string;items:[string,string,AreaIcon][]}[]=[
  {title:'Struttura e contenuti',number:'01',items:[['Gestione entità','Modella le entità e organizza i dati.',Blocks],['Gestione organigramma','Gruppi, ruoli e profili applicativi.',Network]]},
  {title:'Accessi e responsabilità',number:'02',items:[['Gestione utenti','Utenti e configurazione dei profili.',Users],['Definizione ruoli applicativi','Permessi e ruoli disponibili.',KeyRound]]},
  {title:'Automazione',number:'03',items:[['Gestione regole','Condizioni e comportamenti applicativi.',SlidersHorizontal],['Gestione workflow','Processi BPMN: bozze e versioni.',Workflow]]}
];

export function Aree(){
 const [active,setActive]=useState<string|null>(null);const [menu,setMenu]=useState(false);
 return <div className="areas-home"><header className="ah-bar"><button className="ah-menu" aria-label={menu?'Chiudi menu':'Apri menu'} onClick={()=>setMenu(!menu)}>{menu?<X/>:<Menu/>}</button><img src={brand} alt="Sinergia"/><span className="ah-slash"/><span className="ah-label">Amministrazione</span><span className="ah-grow"/><button className="ah-support" onClick={()=>setActive('Supporto')}>Supporto <CircleHelp size={16}/></button><button className="ah-avatar" aria-label="Profilo">AG</button></header>
 {menu&&<nav className="ah-menu-list">{groups.flatMap(g=>g.items.map(([n])=>n)).map(n=><button key={n} onClick={()=>{setActive(n);setMenu(false)}}>{n}<ChevronRight size={15}/></button>)}</nav>}
 <main className="ah-main"><div className="ah-overline"><span>IMPOSTAZIONI DI SISTEMA</span><span>6 DESTINAZIONI</span></div><div className="ah-title-line"><div><h1>Pannello di amministrazione</h1><p>Un luogo per configurare dati, accessi e processi.</p></div><span className="ah-mark">SA<span>·</span>01</span></div>
 <div className="ah-groups">{groups.map((group,gi)=><section className={`ah-group ah-group-${gi}`} key={group.number}><div className="ah-group-head"><span>{group.number}</span><h2>{group.title}</h2><i/></div><div className="ah-list">{group.items.map(([name,desc,Icon],i)=><button className="ah-row" key={name} onClick={()=>setActive(name)}><span className="ah-icon"><Icon size={19}/></span><span className="ah-row-copy"><strong>{name}</strong><small>{desc}</small></span><ArrowUpRight size={17} className="ah-arrow"/></button>)}</div></section>)}</div>
 <div className="ah-note"><Shield size={16}/><span>La configurazione del workflow su una specifica entità si trova in <button onClick={()=>setActive('Gestione entità')}>Gestione entità</button>.</span></div><footer>Sinergia <span>/</span> Pannello di amministrazione</footer></main>
 {active&&<div className="ah-overlay" onClick={()=>setActive(null)}><section className="ah-modal" role="dialog" aria-modal="true" aria-label={active} onClick={e=>e.stopPropagation()}><button aria-label="Chiudi" className="ah-x" onClick={()=>setActive(null)}><X/></button><span className="ah-overline">CONFIGURAZIONE</span><h2>{active}</h2><p>Questa è un’anteprima della navigazione. Nessuna modifica viene salvata.</p><button className="ah-modal-button" onClick={()=>setActive(null)}>Torna alla panoramica</button></section></div>}</div>
}
