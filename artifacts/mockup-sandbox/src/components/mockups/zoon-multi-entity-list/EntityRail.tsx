import {useState} from 'react';
import './_group.css';
import {entities, total} from './_shared/data';
import {Frame, Toolbar, Mi, Cell} from './_shared/Frame';

// Proposal B: vertical rail of entities inside the central area (scales to many entity types), table with entity-specific columns.
export function EntityRail() {
  const [sel, setSel] = useState('pf');
  const e = entities.find(x => x.id === sel)!;
  return (
    <Frame>
      <div style={{display: 'flex', flex: 1, minHeight: 0}}>
        <div style={{width: 210, background: '#f6f7fb', borderRight: '1px solid #e1e3ea', padding: '10px 8px', flexShrink: 0}}>
          <div style={{fontSize: 11, color: '#666', padding: '4px 8px 8px', letterSpacing: '.4px'}}>ENTITÀ TROVATE · {entities.length}</div>
          {entities.map(x => {
            const on = x.id === sel;
            return (
              <button key={x.id} onClick={() => setSel(x.id)} style={{width: '100%', display: 'flex', alignItems: 'center', gap: 8, padding: '9px 10px', borderRadius: 6, marginBottom: 2, background: on ? '#fff' : 'transparent', boxShadow: on ? '0 1px 3px rgba(0,0,0,.15)' : 'none', borderLeft: on ? '3px solid #e8622c' : '3px solid transparent', textAlign: 'left', color: '#32385a', fontWeight: on ? 500 : 400}}>
                <Mi n={x.icon} s={18}/><span style={{flex: 1}}>{x.label}</span><span className="num" style={{margin: 0}}>{x.rows.length}</span>
              </button>);
          })}
          <div style={{borderTop: '1px solid #dfe2ea', margin: '10px 4px 0', paddingTop: 10, fontSize: 12, color: '#555', display: 'flex', gap: 6, alignItems: 'center'}}><Mi n="select_all" s={18}/>Totale <b style={{marginLeft: 'auto'}}>{total}</b></div>
        </div>
        <div style={{flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column'}}>
          <Toolbar extra={<div style={{display: 'flex', alignItems: 'center', gap: 8, fontWeight: 500, fontSize: 15, color: '#32385a'}}><Mi n={e.icon}/>{e.label}</div>}/>
          <div style={{overflow: 'auto', flex: 1}}>
            <table>
              <thead><tr><th style={{width: 36}}><input type="checkbox"/></th><th style={{width: 30}}/><th>Titolo</th>{e.cols.map(c => <th key={c.key}>{c.label}</th>)}<th>Ultima modifica</th><th style={{textAlign: 'right'}}>Azioni</th></tr></thead>
              <tbody>{e.rows.map((r, i) => <tr key={i}><td><input type="checkbox"/></td><td><Mi n="star" s={20}/></td><td><a>{r.t}</a></td>{e.cols.map(c => <td key={c.key}><Cell v={r[c.key]} chip={c.chip} k={c.key}/></td>)}<td>{r.m}</td><td style={{textAlign: 'right'}}><button className="btn">Azioni ▾</button></td></tr>)}</tbody>
            </table>
          </div>
        </div>
      </div>
    </Frame>
  );
}
