import {useState} from 'react';
import './_group.css';
import {Shell, Toolbar, DeviceTabs, FieldBox, Mi, fields, sections, pack, devices} from './_shared/data';

// B: structure tree (sections/rows/fields) + canvas + inspector, with copy-between-devices and warnings.
export function ThreePanels() {
  const [dev, setDev] = useState('tablet');
  const [sel, setSel] = useState(5);
  const f = fields[sel];
  return (
    <Shell title="layoutPa" actions={<Toolbar/>}>
      <div style={{width: 260, borderRight: '1px solid #e1e3ea', padding: 12, overflow: 'auto', background: '#fafbfd'}}>
        <div style={{fontSize: 11, color: '#777', letterSpacing: .5, marginBottom: 8}}>STRUTTURA</div>
        {sections.map(s => (
          <div key={s.name} style={{marginBottom: 8}}>
            <div style={{display: 'flex', gap: 6, alignItems: 'center', fontWeight: 500}}><Mi n="expand_more" s={18}/><Mi n="view_agenda" s={18}/>{s.it}<span className="chip" style={{marginLeft: 'auto'}}>{s.fields.length}</span></div>
            {pack(s.fields, dev).map((row, ri) => (
              <div key={ri} style={{marginLeft: 22}}>
                <div style={{fontSize: 11, color: '#888', padding: '3px 0'}}>Riga {ri + 1} · {row.reduce((n, i) => n + fields[i].span[dev], 0)}/12</div>
                {row.map(i => <div key={i} onClick={() => setSel(i)} style={{display: 'flex', gap: 6, alignItems: 'center', padding: '4px 6px', marginLeft: 8, borderRadius: 4, cursor: 'pointer', background: sel === i ? '#e4e7f0' : 'transparent', fontWeight: sel === i ? 500 : 400}}><Mi n={fields[i].icon} s={16}/>{fields[i].label}</div>)}
              </div>))}
          </div>))}
        <button className="btn" style={{marginTop: 8}}><Mi n="add" s={16}/>Sezione</button>
        <div style={{marginTop: 18, padding: 10, background: '#fff3df', borderRadius: 6, fontSize: 12, color: '#7a4a00', display: 'flex', gap: 6}}><Mi n="warning" s={18}/>2 righe incomplete su Tablet (6/12): Codice IPA, Codice SDI</div>
      </div>
      <div style={{flex: 1, background: '#eceef3', padding: 16, overflow: 'auto'}}>
        <div style={{display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12}}>
          <DeviceTabs cur={dev} set={setDev}/>
          <button className="btn"><Mi n="content_copy" s={16}/>Copia da Laptop ▾</button>
        </div>
        {sections.map(s => (
          <div key={s.name} style={{background: '#fff', borderRadius: 6, marginBottom: 12, boxShadow: '0 1px 3px rgba(0,0,0,.12)'}}>
            <div style={{padding: '8px 12px', fontWeight: 500, borderBottom: '1px solid #eceef3', display: 'flex', alignItems: 'center', gap: 8}}><Mi n="drag_indicator" s={18}/>{s.it}</div>
            <div style={{padding: 12, display: 'flex', flexDirection: 'column', gap: 10}}>
              {pack(s.fields, dev).map((row, ri) => (
                <div key={ri} style={{display: 'grid', gridTemplateColumns: 'repeat(12,1fr)', gap: 10}}>
                  {row.map(i => <div key={i} style={{gridColumn: `span ${fields[i].span[dev]}`}}><FieldBox fl={fields[i]} sel={sel === i} onClick={() => setSel(i)}/></div>)}
                </div>))}
            </div>
          </div>))}
      </div>
      <div style={{width: 280, borderLeft: '1px solid #e1e3ea', padding: 14}}>
        <div style={{fontSize: 11, color: '#777', letterSpacing: .5}}>PROPRIETÀ</div>
        <div style={{fontWeight: 500, fontSize: 15, margin: '4px 0 12px'}}>{f.label}</div>
        {[['Sezione', 'Recapiti e sede'], ['Riga', '2'], ['Colonna iniziale', '1']].map(([k, v]) => <div key={k} style={{marginBottom: 10}}><div style={{fontSize: 11, color: '#777'}}>{k}</div><input className="f" defaultValue={v}/></div>)}
        <div style={{fontSize: 11, color: '#777', margin: '14px 0 6px'}}>LARGHEZZA PER DISPOSITIVO (colonne su 12)</div>
        {devices.map(d => <div key={d.id} style={{display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6}}><span style={{width: 24, height: 24, borderRadius: 4, background: d.color, display: 'grid', placeItems: 'center'}}><Mi n={d.icon} s={14}/></span><div style={{flex: 1, height: 6, background: '#e4e7f0', borderRadius: 3}}><div style={{width: `${f.span[d.id] / 12 * 100}%`, height: 6, background: '#32385a', borderRadius: 3}}/></div><b style={{width: 22, textAlign: 'right'}}>{f.span[d.id]}</b></div>)}
        <button className="btn" style={{marginTop: 14, color: '#b3261e'}}><Mi n="remove_circle_outline" s={16}/>Rimuovi dal layout</button>
      </div>
    </Shell>
  );
}
