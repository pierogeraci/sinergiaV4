export const devices = [
  {id: 'mobile', label: 'Mobile', icon: 'smartphone', color: '#f9d5d8', w: 12},
  {id: 'tablet', label: 'Tablet', icon: 'tablet_mac', color: '#d4ecf5', w: 12},
  {id: 'laptop', label: 'Laptop', icon: 'laptop', color: '#d6ecd8', w: 12},
  {id: 'desktop', label: 'Desktop', icon: 'desktop_windows', color: '#fdf0c7', w: 12},
];
export type Fld = {name: string; label: string; type: string; icon: string; span: Record<string, number>};
const f = (name: string, label: string, type: string, icon: string, m: number, t: number, l: number, d: number): Fld =>
  ({name, label, type, icon, span: {mobile: m, tablet: t, laptop: l, desktop: d}});
export const fields: Fld[] = [
  f('ipaCode', 'Codice IPA', 'Testo', 'text_fields', 12, 6, 4, 3),
  f('officialName', 'Denominazione', 'Testo', 'text_fields', 12, 12, 8, 6),
  f('taxCode', 'Codice fiscale', 'Testo', 'text_fields', 12, 6, 4, 3),
  f('paCategory', 'Categoria', 'Tendina', 'arrow_drop_down_circle', 12, 6, 4, 3),
  f('institutionalPec', 'PEC istituzionale', 'Email', 'mail', 12, 12, 6, 6),
  f('headOfficeAddress', 'Sede legale', 'Struttura', 'account_tree', 12, 12, 12, 12),
  f('state', 'Stato', 'Tendina', 'arrow_drop_down_circle', 12, 6, 4, 3),
  f('origin', 'Origine', 'Tendina', 'arrow_drop_down_circle', 12, 6, 4, 3),
  f('contacts', 'Contatti', 'Struttura', 'account_tree', 12, 12, 12, 12),
  f('sdlCode', 'Codice SDI', 'Testo', 'text_fields', 12, 6, 4, 3),
];
export const sections = [
  {name: 'anagrafica', it: 'Dati anagrafici', en: 'Registry data', fields: [0, 1, 2, 3]},
  {name: 'recapiti', it: 'Recapiti e sede', en: 'Contacts', fields: [4, 5, 8]},
  {name: 'gestione', it: 'Gestione', en: 'Management', fields: [6, 7, 9]},
];
export const Mi = ({n, s}: {n: string; s?: number}) => <span className="mi" style={s ? {fontSize: s} : undefined}>{n}</span>;
// Pack fields of a section into 12-col rows for a given device.
export function pack(idx: number[], dev: string) {
  const rows: number[][] = []; let cur: number[] = []; let used = 0;
  idx.forEach(i => { const s = fields[i].span[dev]; if (used + s > 12) { rows.push(cur); cur = []; used = 0; } cur.push(i); used += s; });
  if (cur.length) rows.push(cur);
  return rows;
}
export const used = new Set(sections.flatMap(s => s.fields));
export const Shell = ({title, children, actions}: {title: string; children: React.ReactNode; actions?: React.ReactNode}) => (
  <div className="al">
    <div style={{height: 46, borderBottom: '1px solid #e1e3ea', display: 'flex', alignItems: 'center', padding: '0 16px', gap: 16}}>
      <Mi n="apps"/><b style={{color: '#32385a'}}>Gestione entità</b><span style={{color: '#888'}}>›</span><span>PA Italiana (pa)</span><span style={{color: '#888'}}>›</span><span style={{color: '#e8622c', fontWeight: 500}}>Layout</span>
      <div style={{flex: 1}}/><div style={{width: 30, height: 30, borderRadius: '50%', background: '#32385a', color: '#fff', display: 'grid', placeItems: 'center', fontSize: 12}}>AG</div>
    </div>
    <div style={{padding: '12px 20px', display: 'flex', alignItems: 'center', gap: 16, borderBottom: '1px solid #eceef3'}}>
      <div style={{flex: 1}}><div style={{fontWeight: 500, fontSize: 16}}>{title}</div><div style={{fontSize: 12, color: '#777'}}>Ultima modifica 11/10/2026 11:20 · admin · <span className="chip">Salvato</span></div></div>
      {actions}
    </div>
    <div style={{flex: 1, minHeight: 0, display: 'flex'}}>{children}</div>
  </div>
);
export const Toolbar = () => (
  <>
    <button className="btn" title="Annulla"><Mi n="undo" s={18}/></button>
    <button className="btn" title="Ripeti"><Mi n="redo" s={18}/></button>
    <button className="btn"><Mi n="visibility" s={18}/>Anteprima Client</button>
    <button className="btn">Annulla</button><button className="btn p"><Mi n="save" s={18}/>Salva</button>
  </>
);
export const DeviceTabs = ({cur, set}: {cur: string; set: (d: string) => void}) => (
  <div style={{display: 'flex', gap: 8}}>
    {devices.map(d => <button key={d.id} className={`dev ${cur === d.id ? 'on' : ''}`} style={{background: d.color}} onClick={() => set(d.id)}><Mi n={d.icon} s={18}/>{d.label}</button>)}
  </div>
);
export const FieldBox = ({fl, sel, onClick, handle}: {fl: Fld; sel?: boolean; onClick?: () => void; handle?: boolean}) => (
  <div onClick={onClick} className={sel ? 'sel' : ''} style={{background: '#fff', border: '1px solid #cfd3dc', borderRadius: 4, borderBottom: '2px solid #8a90a8', padding: '8px 10px 6px', position: 'relative', height: 52, cursor: 'pointer'}}>
    <div style={{fontSize: 11, color: '#666'}}>{fl.label}</div>
    <div style={{color: '#aaa', display: 'flex', alignItems: 'center', gap: 4, marginTop: 2, fontSize: 12}}><Mi n={fl.icon} s={14}/>{fl.type}</div>
    {handle && <span className="mi" style={{position: 'absolute', right: -1, top: '50%', marginTop: -10, fontSize: 18, color: '#e8622c', cursor: 'ew-resize', background: '#fff', borderRadius: 4}}>drag_indicator</span>}
  </div>
);
// Real Admin frame: top bar + entity tree drawer (always open in the design) + central area.
const ents = ['Asset Documento(Asset…', 'Documento Ufficiale(d…', 'Documento di Predisp…', 'Documento(document)', 'Titolario(titolario)', 'Fascicolo(fascicolo)', 'Archivio(archivio)', 'Analisi Precontrattural…', 'prova(prova)', 'Progetto(progetto)', 'Soggetto Anagrafico(…', 'PA Estera (PAE)(pae)', 'Persona Fisica (PF)(n…', 'Persona Giuridica (PG…'];
const kids: [string, string][] = [['spa', 'Property'], ['computer', 'Contenuti'], ['lock', 'Permessi'], ['policy', 'Policy'], ['bolt', 'Azioni'], ['schedule', 'Job'], ['account_tree', 'Workflow'], ['dashboard_customize', 'Layout']];
export const Drawer = () => (
  <div style={{width: 300, borderRight: '1px solid #e1e3ea', overflow: 'auto', flexShrink: 0, background: '#fff'}}>
    <div style={{display: 'flex', alignItems: 'center', gap: 10, padding: '12px 14px'}}>
      <div style={{width: 30, height: 30, borderRadius: '50%', background: '#e4e7f0', display: 'grid', placeItems: 'center'}}><Mi n="account_tree" s={16}/></div>
      <div><b>Entità</b><div style={{fontSize: 12, color: '#777'}}>Vista ad albero</div></div>
    </div>
    {ents.map(e => <div key={e} style={{display: 'flex', alignItems: 'center', gap: 6, padding: '6px 10px', fontSize: 12.5, background: e.startsWith('prova') ? '#fdc21f' : 'transparent'}}><Mi n="chevron_right" s={18}/><span style={{color: '#2eb872'}}><Mi n="view_quilt" s={16}/></span>{e}</div>)}
    <div style={{display: 'flex', alignItems: 'center', gap: 6, padding: '6px 10px', fontSize: 12.5, background: '#e4e7f0'}}><Mi n="expand_more" s={18}/><span style={{color: '#2eb872'}}><Mi n="view_quilt" s={16}/></span><i>PA Italiana(pa)</i><span style={{flex: 1}}/><Mi n="cloud_off" s={14}/></div>
    {kids.map(([ic, k]) => <div key={k} style={{display: 'flex', alignItems: 'center', gap: 6, padding: '6px 10px 6px 28px', fontSize: 12.5, background: k === 'Layout' ? '#d9dcf0' : 'transparent', fontWeight: k === 'Layout' ? 700 : 400}}><Mi n="chevron_right" s={18}/><span style={{color: '#666'}}><Mi n={ic} s={16}/></span>{k}<span style={{flex: 1}}/><Mi n="add" s={18}/></div>)}
    {['Cartella Anagrafica(p…', 'Anagrafica(registry)'].map(e => <div key={e} style={{display: 'flex', alignItems: 'center', gap: 6, padding: '6px 10px', fontSize: 12.5}}><Mi n="chevron_right" s={18}/><span style={{color: '#2eb872'}}><Mi n="view_quilt" s={16}/></span>{e}</div>)}
  </div>
);
export const Central = ({title, children, actions}: {title: string; children: React.ReactNode; actions?: React.ReactNode}) => (
  <div className="al" style={{height: '100vh'}}>
    <div style={{height: 42, borderBottom: '1px solid #e1e3ea', display: 'flex', alignItems: 'center', padding: '0 16px', flexShrink: 0}}>
      <Mi n="apps"/><div style={{flex: 1}}/><div style={{width: 28, height: 28, borderRadius: '50%', background: '#32385a', color: '#fff', display: 'grid', placeItems: 'center', fontSize: 11}}>AG</div>
    </div>
    <div style={{flex: 1, minHeight: 0, display: 'flex'}}>
      <Drawer/>
      <div style={{flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column'}}>
        <div style={{padding: '10px 20px', display: 'flex', alignItems: 'center', gap: 12, borderBottom: '1px solid #eceef3'}}>
          <div style={{flex: 1}}><div style={{fontWeight: 500, fontSize: 16}}>{title}</div><div style={{fontSize: 12, color: '#777'}}>Layout di PA Italiana · ultima modifica 11/10/2026 11:20 · admin · <span className="chip">Salvato</span></div></div>
          {actions}
        </div>
        <div style={{flex: 1, minHeight: 0, display: 'flex'}}>{children}</div>
      </div>
    </div>
  </div>
);
