import {useState} from 'react';
import './_group.css';
import {Central, Toolbar, DeviceTabs, FieldBox, Mi, fields, sections, pack, used} from './_shared/data';

// A: WYSIWYG editor – canvas looks like the real form; resize by dragging; palette with search and used/unused state.
export function VisualEditorTray() {
  const [dev, setDev] = useState('desktop');
  const [sel, setSel] = useState(1);
  const width = dev === 'mobile' ? 340 : dev === 'tablet' ? 520 : 640;
  const f = fields[sel];
  return (
    <Central title="layoutPa" actions={<Toolbar/>}>
      <div style={{flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column'}}>
      <div style={{flex: 1, background: '#eceef3', padding: 18, overflow: 'auto', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12}}>
        <div style={{display: 'flex', width: '100%', justifyContent: 'space-between', alignItems: 'center'}}>
          <DeviceTabs cur={dev} set={setDev}/>
          <span style={{color: '#666', fontSize: 12}}>Larghezza simulata {width}px · griglia a 12 colonne</span>
        </div>
        <div style={{width, background: '#fff', borderRadius: 6, boxShadow: '0 2px 8px rgba(0,0,0,.15)', padding: 16}}>
          {sections.map((s, si) => (
            <div key={s.name} style={{marginBottom: 14, border: '1px solid #e1e3ea', borderRadius: 6}}>
              <div style={{display: 'flex', alignItems: 'center', gap: 8, padding: '8px 12px', background: '#f6f7fb', borderBottom: '1px solid #e1e3ea'}}>
                <Mi n="drag_indicator" s={18}/><b>{s.it}</b><span style={{color: '#888', fontSize: 12}}>{s.en} · {s.name}</span><div style={{flex: 1}}/>
                <Mi n="edit" s={18}/><Mi n="content_copy" s={18}/><Mi n="delete" s={18}/>
              </div>
              <div style={{padding: 12, display: 'flex', flexDirection: 'column', gap: 10}}>
                {pack(s.fields, dev).map((row, ri) => (
                  <div key={ri} style={{display: 'grid', gridTemplateColumns: 'repeat(12,1fr)', gap: 10, backgroundImage: 'linear-gradient(90deg,rgba(50,56,90,.05) 1px,transparent 1px)'}}>
                    {row.map(i => <div key={i} style={{gridColumn: `span ${fields[i].span[dev]}`}}><FieldBox fl={fields[i]} sel={sel === i} onClick={() => setSel(i)} handle={sel === i}/></div>)}
                  </div>))}
                <div style={{border: '1px dashed #b9bfd0', borderRadius: 4, padding: 8, textAlign: 'center', color: '#888', fontSize: 12}}>Trascina qui un campo per aggiungerlo a una nuova riga</div>
              </div>
            </div>))}
          <button className="btn"><Mi n="add" s={18}/>Aggiungi sezione</button>
        </div>
      </div>
      <div style={{borderTop: '1px solid #e1e3ea', background: '#fafbfd', padding: '8px 14px'}}>
        <div style={{display: 'flex', alignItems: 'center', gap: 10, marginBottom: 6}}>
          <span style={{fontSize: 11, color: '#777', letterSpacing: .5}}>CAMPO</span><b>{f.label}</b><span className="chip">{f.name}</span>
          <span style={{fontSize: 12}}>Larghezza {dev}:</span>
          <button className="btn" style={{padding: '0 8px'}}>−</button><b>{f.span[dev]}/12</b><button className="btn" style={{padding: '0 8px'}}>+</button>
          <label style={{fontSize: 12, display: 'flex', gap: 4, alignItems: 'center'}}><input type="checkbox"/> tutti i dispositivi</label>
          <div style={{flex: 1}}/>
          <div style={{display: 'flex', alignItems: 'center', gap: 6, border: '1px solid #d9dce3', borderRadius: 4, padding: '2px 8px', color: '#888'}}><Mi n="search" s={16}/>Cerca campo...</div>
        </div>
        <div style={{display: 'flex', gap: 6, overflowX: 'auto', paddingBottom: 2}}>
          {fields.map((x, i) => (
            <div key={x.name} style={{display: 'flex', alignItems: 'center', gap: 6, padding: '5px 8px', border: '1px solid #e1e3ea', borderRadius: 4, opacity: used.has(i) ? .5 : 1, background: '#fff', whiteSpace: 'nowrap'}}>
              <Mi n={x.icon} s={16}/>{x.label}{used.has(i) ? <Mi n="check_circle" s={14}/> : <span className="chip">nuovo</span>}
            </div>))}
        </div>
      </div>
      </div>
    </Central>
  );
}
