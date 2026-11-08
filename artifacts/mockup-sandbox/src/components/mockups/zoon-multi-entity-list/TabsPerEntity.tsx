import {useState} from 'react';
import './_group.css';
import {entities, total} from './_shared/data';
import {Frame, Toolbar, Mi, Cell} from './_shared/Frame';

// Proposal A: one tab per entity found in the folder; each tab = its own columns.
export function TabsPerEntity() {
  const [tab, setTab] = useState('pa');
  const e = entities.find(x => x.id === tab);
  const tabs = [{id: 'all', label: 'Tutti', icon: 'view_list', n: total}, ...entities.map(x => ({id: x.id, label: x.label, icon: x.icon, n: x.rows.length}))];
  return (
    <Frame>
      <div style={{display: 'flex', alignItems: 'flex-end', borderBottom: '1px solid #d9dce3', padding: '0 8px', background: '#fff', gap: 2}}>
        {tabs.map(t => {
          const on = t.id === tab;
          return (
            <button key={t.id} onClick={() => setTab(t.id)} style={{display: 'flex', alignItems: 'center', gap: 6, padding: '11px 14px', fontWeight: on ? 500 : 400, color: on ? '#32385a' : '#555', borderBottom: on ? '3px solid #e8622c' : '3px solid transparent', whiteSpace: 'nowrap'}}>
              <Mi n={t.icon} s={18}/>{t.label}<span className="num" style={on ? {background: '#32385a', color: '#fff'} : undefined}>{t.n}</span>
            </button>);
        })}
      </div>
      <Toolbar extra={<span style={{fontSize: 12, color: '#555'}}>Colonne di <b>{tab === 'all' ? 'default' : e!.label}</b> · ereditate dai campi visibili in tabella</span>}/>
      <div style={{overflow: 'auto', flex: 1}}>
        <table>
          <thead><tr>
            <th style={{width: 36}}><input type="checkbox"/></th><th style={{width: 30}}/>
            <th>Titolo</th>
            {tab === 'all' ? <><th>Entità</th><th>Trovato in</th></> : e!.cols.map(c => <th key={c.key}>{c.label}</th>)}
            <th>Ultima modifica</th><th style={{textAlign: 'right'}}>Azioni</th>
          </tr></thead>
          <tbody>
            {(tab === 'all' ? entities.flatMap(x => x.rows.map(r => ({x, r}))) : e!.rows.map(r => ({x: e!, r}))).map(({x, r}, i) => (
              <tr key={i}>
                <td><input type="checkbox"/></td><td><Mi n="star" s={20}/></td>
                <td><a>{r.t}</a></td>
                {tab === 'all' ? <><td><span className="chip">{x.label}</span></td><td><span className="chip">Anagrafica esterna</span></td></>
                  : x.cols.map(c => <td key={c.key}><Cell v={r[c.key]} chip={c.chip} k={c.key}/></td>)}
                <td>{r.m}</td><td style={{textAlign: 'right'}}><button className="btn">Azioni ▾</button></td>
              </tr>))}
          </tbody>
        </table>
      </div>
    </Frame>
  );
}
