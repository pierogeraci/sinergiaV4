import './_group.css';
import {Central, Toolbar, DeviceTabs, FieldBox, Mi, fields, sections, pack} from './_shared/data';

// D: no permanent side panels. Floating toolbar on the selected field, "+ Campo" opens a searchable popover, optional compare with a second device.
export function FloatingCanvas() {
  const dev = 'desktop'; const sel = 1; const f = fields[sel];
  const presets = [['¼', 3], ['⅓', 4], ['½', 6], ['⅔', 8], ['1', 12]] as const;
  return (
    <Central title="layoutPa" actions={<Toolbar/>}>
      <div style={{flex: 1, minWidth: 0, background: '#eceef3', padding: '14px 20px', overflow: 'auto', position: 'relative'}}>
        <div style={{display: 'flex', alignItems: 'center', gap: 12, marginBottom: 12}}>
          <DeviceTabs cur={dev} set={() => {}}/>
          <label style={{display: 'flex', alignItems: 'center', gap: 6, fontSize: 12}}><span style={{width: 34, height: 18, borderRadius: 9, background: '#32385a', position: 'relative'}}><span style={{position: 'absolute', right: 2, top: 2, width: 14, height: 14, borderRadius: 7, background: '#fff'}}/></span>Confronta con <b>Mobile</b></label>
          <div style={{flex: 1}}/><span style={{fontSize: 12, color: '#666'}}>10 campi · 3 sezioni · nessun campo non collocato</span>
        </div>
        <div style={{display: 'flex', gap: 16, alignItems: 'flex-start'}}>
          <div style={{flex: 1, minWidth: 0, background: '#fff', borderRadius: 6, boxShadow: '0 2px 8px rgba(0,0,0,.15)', padding: 14}}>
            {sections.map((s, si) => (
              <div key={s.name} style={{marginBottom: 12, border: '1px solid #e1e3ea', borderRadius: 6}}>
                <div style={{display: 'flex', alignItems: 'center', gap: 8, padding: '6px 12px', background: '#f6f7fb', borderBottom: '1px solid #e1e3ea'}}>
                  <Mi n="drag_indicator" s={18}/><b>{s.it}</b><span style={{color: '#888', fontSize: 12}}>{s.name}</span><div style={{flex: 1}}/>
                  <button className="btn" style={{padding: '2px 10px', position: 'relative'}}><Mi n="add" s={16}/>Campo</button><Mi n="more_vert" s={18}/>
                </div>
                <div style={{padding: 12, display: 'flex', flexDirection: 'column', gap: 10}}>
                  {pack(s.fields, dev).map((row, ri) => (
                    <div key={ri} style={{display: 'grid', gridTemplateColumns: 'repeat(12,1fr)', gap: 10}}>
                      {row.map(i => (
                        <div key={i} style={{gridColumn: `span ${fields[i].span[dev]}`, position: 'relative'}}>
                          {sel === i && <div style={{position: 'absolute', top: -38, left: 0, zIndex: 3, background: '#32385a', color: '#fff', borderRadius: 6, padding: '4px 6px', display: 'flex', alignItems: 'center', gap: 4, boxShadow: '0 2px 6px rgba(0,0,0,.3)', whiteSpace: 'nowrap'}}>
                            {presets.map(([l, n]) => <span key={l} style={{padding: '2px 7px', borderRadius: 4, background: f.span[dev] === n ? '#fff' : 'transparent', color: f.span[dev] === n ? '#32385a' : '#fff', fontWeight: 500}}>{l}</span>)}
                            <span style={{opacity: .4}}>|</span><Mi n="remove" s={16}/><b>{f.span[dev]}</b><Mi n="add" s={16}/><span style={{opacity: .4}}>|</span><Mi n="content_copy" s={16}/><Mi n="delete" s={16}/>
                          </div>}
                          <FieldBox fl={fields[i]} sel={sel === i} onClick={() => {}} handle={sel === i}/>
                        </div>))}
                    </div>))}
                </div>
              </div>))}
            <button className="btn"><Mi n="add" s={18}/>Aggiungi sezione</button>
          </div>
          <div style={{width: 190, flexShrink: 0}}>
            <div style={{fontSize: 11, color: '#777', letterSpacing: .5, marginBottom: 6, display: 'flex', alignItems: 'center', gap: 4}}><Mi n="smartphone" s={14}/>MOBILE · CONFRONTO</div>
            <div style={{background: '#fff', borderRadius: 6, padding: 8, boxShadow: '0 1px 4px rgba(0,0,0,.15)'}}>
              {sections.map(s => pack(s.fields, 'mobile').map((row, ri) => <div key={s.name + ri} style={{display: 'grid', gridTemplateColumns: 'repeat(12,1fr)', gap: 3, marginBottom: 3}}>{row.map(i => <div key={i} style={{gridColumn: `span ${fields[i].span.mobile}`, background: i === sel ? '#ffd9c8' : '#f9d5d8', border: i === sel ? '1px solid #e8622c' : '1px solid #d9a9ae', borderRadius: 2, height: 20, fontSize: 9, padding: '2px 4px', overflow: 'hidden', whiteSpace: 'nowrap'}}>{fields[i].label}</div>)}</div>))}
            </div>
          </div>
        </div>
        <div style={{position: 'absolute', left: 340, top: 180, width: 280, background: '#fff', borderRadius: 8, boxShadow: '0 6px 24px rgba(0,0,0,.28)', border: '1px solid #d9dce3', zIndex: 5}}>
          <div style={{display: 'flex', alignItems: 'center', gap: 6, padding: '8px 10px', borderBottom: '1px solid #eceef3', color: '#888'}}><Mi n="search" s={18}/>Cerca tra i campi non collocati…</div>
          <div style={{padding: 6, fontSize: 12.5}}>
            {[['Codice SDI', 'Testo', 'text_fields'], ['Origine', 'Tendina', 'arrow_drop_down_circle'], ['Note interne', 'Testo lungo', 'notes']].map(([a, b, ic]) => <div key={a} style={{display: 'flex', alignItems: 'center', gap: 8, padding: '7px 8px', borderRadius: 4, background: a === 'Origine' ? '#e4e7f0' : 'transparent'}}><Mi n={ic} s={16}/><span style={{flex: 1}}>{a}</span><span style={{color: '#888'}}>{b}</span></div>)}
            <div style={{padding: '6px 8px', color: '#888', fontSize: 11}}>↑↓ per scegliere · Invio per aggiungere in coda alla sezione</div>
          </div>
        </div>
      </div>
    </Central>
  );
}
