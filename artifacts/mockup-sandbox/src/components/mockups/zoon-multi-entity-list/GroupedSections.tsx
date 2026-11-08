import {useState} from 'react';
import './_group.css';
import {entities} from './_shared/data';
import {Frame, Toolbar, Mi, Cell} from './_shared/Frame';

// Proposal C: single scroll, one collapsible section per entity, each with its own header row and columns; chips jump to a section.
export function GroupedSections() {
  const [closed, setClosed] = useState<string[]>(['pae']);
  const toggle = (id: string) => setClosed(v => v.includes(id) ? v.filter(x => x !== id) : [...v, id]);
  return (
    <Frame>
      <Toolbar extra={<div style={{display: 'flex', gap: 8, flexWrap: 'wrap'}}>
        {entities.map(x => <a key={x.id} className="chip" style={{background: '#e4e7f0', color: '#32385a', display: 'inline-flex', alignItems: 'center', gap: 4}}><Mi n={x.icon} s={14}/>{x.label} · {x.rows.length}</a>)}
      </div>}/>
      <div style={{overflow: 'auto', flex: 1, padding: '0 12px 16px'}}>
        {entities.map(x => {
          const c = closed.includes(x.id);
          return (
            <section key={x.id} style={{marginBottom: 14, border: '1px solid #dfe2ea', borderRadius: 8, overflow: 'hidden'}}>
              <button onClick={() => toggle(x.id)} style={{width: '100%', display: 'flex', alignItems: 'center', gap: 8, padding: '10px 12px', background: '#f6f7fb', borderBottom: c ? 0 : '1px solid #dfe2ea', color: '#32385a', fontWeight: 500, textAlign: 'left'}}>
                <Mi n={c ? 'chevron_right' : 'expand_more'}/><Mi n={x.icon} s={18}/>{x.label}<span className="num">{x.rows.length}</span>
                <span style={{marginLeft: 'auto', fontSize: 11, fontWeight: 400, color: '#666'}}>{c ? 'Espandi' : `${x.cols.length} colonne`}</span>
              </button>
              {!c && <table>
                <thead><tr><th style={{width: 36}}><input type="checkbox"/></th><th style={{width: 30}}/><th>Titolo</th>{x.cols.map(k => <th key={k.key}>{k.label}</th>)}<th>Ultima modifica</th><th style={{textAlign: 'right'}}>Azioni</th></tr></thead>
                <tbody>{x.rows.map((r, i) => <tr key={i}><td><input type="checkbox"/></td><td><Mi n="star" s={20}/></td><td><a>{r.t}</a></td>{x.cols.map(k => <td key={k.key}><Cell v={r[k.key]} chip={k.chip} k={k.key}/></td>)}<td>{r.m}</td><td style={{textAlign: 'right'}}><button className="btn">Azioni ▾</button></td></tr>)}</tbody>
              </table>}
            </section>);
        })}
      </div>
    </Frame>
  );
}
