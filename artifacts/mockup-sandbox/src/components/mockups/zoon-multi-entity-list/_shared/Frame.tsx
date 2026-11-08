import type {ReactNode} from 'react';
import {total} from './data';
export const Mi = ({n, s}: {n: string; s?: number}) => <span className="mi" style={s ? {fontSize: s} : undefined}>{n}</span>;

// Fixed context (header, area tabs, folder tree) so only the central pane differs between proposals.
export function Frame({children, filters}: {children: ReactNode; filters?: ReactNode}) {
  return (
    <div className="ml">
      <div style={{height: 46, display: 'flex', alignItems: 'center', gap: 24, padding: '0 16px', borderBottom: '1px solid #e1e3ea'}}>
        <b style={{fontSize: 20, color: '#32385a', letterSpacing: '.3px', width: 190}}>⬡ Sinergi@</b>
        <div style={{flex: 1, maxWidth: 560, height: 32, background: '#eee', borderRadius: 6, display: 'flex', alignItems: 'center', padding: '0 12px', color: '#777', gap: 10}}><Mi n="search"/>Cerca</div>
        <div style={{flex: 1}}/>
        <div style={{width: 30, height: 30, borderRadius: '50%', background: '#32385a', color: '#fff', display: 'grid', placeItems: 'center', fontSize: 12}}>AG</div>
      </div>
      <div style={{height: 34, display: 'flex', alignItems: 'center', gap: 36, padding: '0 16px', borderBottom: '1px solid #e1e3ea', fontSize: 12, color: '#555', letterSpacing: '.3px'}}>
        <Mi n="apps"/><span>WORKPLACE</span><span style={{color: '#32385a', borderBottom: '2px solid #e8622c', padding: '8px 0'}}>ANAGRAFICHE</span><span>PROGETTI</span><span>ARCHIVI</span><span>DOCUMENTI</span>
      </div>
      <div style={{background: '#eee', padding: '8px 16px 6px', display: 'flex', alignItems: 'flex-end', justifyContent: 'space-between', minHeight: 54}}>
        <div><b style={{fontSize: 13}}>registry</b><div style={{fontSize: 11, color: '#555', marginTop: 10}}>Record visualizzati: <b>{total}</b>/<b>{total}</b> * Filtri applicati: Item = Tutti Items</div></div>
        <button className="btn" style={{background: '#fff', marginBottom: 6}}>Azioni comuni ▾</button>
      </div>
      <div style={{display: 'flex', flex: 1, minHeight: 0}}>
        <div style={{width: 230, borderRight: '1px solid #e1e3ea', padding: '10px 0', fontSize: 12.5, color: '#32385a', flexShrink: 0}}>
          <div style={{padding: '8px 14px', fontWeight: 600, display: 'flex', gap: 8}}><Mi n="home"/>Anagrafiche</div>
          <div style={{margin: '4px 6px', padding: '8px 10px', background: '#e8eaee', borderRadius: 6, fontWeight: 600, display: 'flex', gap: 8}}><Mi n="folder_open"/>Anagrafica esterna</div>
          {['PA Italiane (PAI)', 'PA Estere (PAE)', 'Persone Giuridiche (PG)', 'Persone Fisiche (PF)'].map(x =>
            <div key={x} style={{padding: '8px 10px 8px 34px', display: 'flex', gap: 8}}><Mi n="folder"/>{x}</div>)}
        </div>
        <div style={{flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column'}}>{children}</div>
      </div>
    </div>
  );
}
export const Toolbar = ({extra}: {extra?: ReactNode}) => (
  <div style={{display: 'flex', alignItems: 'center', gap: 10, padding: '8px 12px', justifyContent: 'flex-end'}}>
    {extra}<div style={{flex: 1}}/>
    <div style={{display: 'flex', alignItems: 'center', gap: 6, background: '#fff', border: '1px solid #d9dce3', borderRadius: 4, padding: '4px 10px', width: 190, color: '#777'}}><Mi n="search" s={18}/>Ricerca per...</div>
    <Mi n="view_column"/><Mi n="history"/><Mi n="filter_alt"/>
  </div>
);
export const Pill = ({v}: {v: string}) => {
  const c = v === 'Attivo' ? ['#e3f3e7', '#1e7b34'] : v === 'Sospeso' ? ['#fdeaea', '#b3261e'] : v === 'In verifica' ? ['#fff3df', '#9a5b00'] : ['#e0e0e0', '#333'];
  return <span className="chip" style={{background: c[0], color: c[1]}}>{v}</span>;
};
export const Cell = ({v, chip, k}: {v: string; chip?: boolean; k: string}) =>
  chip ? (k === 'stato' ? <Pill v={v}/> : <span className="chip">{v}</span>) : <>{v}</>;
