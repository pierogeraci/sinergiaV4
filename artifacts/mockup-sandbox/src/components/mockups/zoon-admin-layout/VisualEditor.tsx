import {useState} from 'react';
import './_group.css';
import {Shell, Toolbar, DeviceTabs, FieldBox, Mi, fields, sections, pack, used} from './_shared/data';

// A: WYSIWYG editor – canvas looks like the real form; resize by dragging; palette with search and used/unused state.
export function VisualEditor() {
  const [dev, setDev] = useState('desktop');
  const [sel, setSel] = useState(1);
  const width = dev === 'mobile' ? 380 : dev === 'tablet' ? 640 : dev === 'laptop' ? 820 : 880;
  const f = fields[sel];
  return (
    <Shell title="layoutPa" actions={<Toolbar/>}>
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
      <div style={{width: 300, borderLeft: '1px solid #e1e3ea', display: 'flex', flexDirection: 'column'}}>
        <div style={{padding: 14, borderBottom: '1px solid #e1e3ea'}}>
          <div style={{fontSize: 11, color: '#777', letterSpacing: .5}}>CAMPO SELEZIONATO</div>
          <div style={{fontWeight: 500, fontSize: 15, margin: '4px 0 10px'}}>{f.label} <span className="chip">{f.name}</span></div>
          <div style={{fontSize: 12, marginBottom: 4}}>Larghezza ({dev}) : <b>{f.span[dev]}/12</b></div>
          <div style={{display: 'grid', gridTemplateColumns: 'repeat(12,1fr)', gap: 2}}>{Array.from({length: 12}, (_, k) => <div key={k} style={{height: 16, background: k < f.span[dev] ? '#32385a' : '#e4e7f0', borderRadius: 2}}/>)}</div>
          <label style={{display: 'flex', alignItems: 'center', gap: 6, marginTop: 10, fontSize: 12}}><input type="checkbox"/> Applica a tutti i dispositivi</label>
        </div>
        <div style={{padding: 14, flex: 1, overflow: 'auto'}}>
          <div style={{fontSize: 11, color: '#777', letterSpacing: .5, marginBottom: 6}}>CAMPI DISPONIBILI · {fields.length}</div>
          <div style={{display: 'flex', alignItems: 'center', gap: 6, border: '1px solid #d9dce3', borderRadius: 4, padding: '4px 8px', color: '#888', marginBottom: 8}}><Mi n="search" s={18}/>Cerca campo...</div>
          {fields.map((x, i) => (
            <div key={x.name} style={{display: 'flex', alignItems: 'center', gap: 8, padding: '7px 8px', border: '1px solid #e1e3ea', borderRadius: 4, marginBottom: 4, opacity: used.has(i) ? .55 : 1, background: '#fff'}}>
              <Mi n="drag_indicator" s={16}/><Mi n={x.icon} s={16}/><span style={{flex: 1}}>{x.label}</span>{used.has(i) ? <Mi n="check_circle" s={16}/> : <span className="chip">nuovo</span>}
            </div>))}
        </div>
      </div>
    </Shell>
  );
}
