import './_group.css';
import {Central, Toolbar, Mi, fields, sections, devices} from './_shared/data';

// E: list-style editing with width presets instead of +/-; tablet/mobile inherit from the larger device; sticky mini preview.
export function PresetsInherit() {
  const dev = 'tablet';
  const presets = [['¼', 3], ['⅓', 4], ['½', 6], ['⅔', 8], ['1', 12]] as const;
  const custom = new Set([1, 4]);
  const sp = (i: number) => custom.has(i) ? fields[i].span.tablet : fields[i].span.laptop;
  const rowsOf = (idx: number[]) => { const r: number[][] = []; let c: number[] = []; let u = 0; idx.forEach(i => { if (u + sp(i) > 12) { r.push(c); c = []; u = 0; } c.push(i); u += sp(i); }); if (c.length) r.push(c); return r; };
  return (
    <Central title="layoutPa" actions={<Toolbar/>}>
      <div style={{flex: 1, minWidth: 0, overflow: 'auto', padding: '14px 20px'}}>
        <div style={{display: 'flex', alignItems: 'center', gap: 6, marginBottom: 12}}>
          {devices.slice().reverse().map((d, k) => (
            <div key={d.id} style={{display: 'flex', alignItems: 'center', gap: 6}}>
              {k > 0 && <Mi n="arrow_forward" s={16}/>}
              <span className="dev" style={{background: d.color, boxShadow: d.id === dev ? '0 0 0 2px #32385a' : 'none'}}><Mi n={d.icon} s={18}/>{d.label}</span>
              {k > 0 && <span style={{fontSize: 11, color: '#777'}}>{d.id === dev ? '2 personalizzati' : k === 1 ? '0' : '—'}</span>}
            </div>))}
          <div style={{flex: 1}}/><span style={{fontSize: 12, color: '#666'}}>Tablet eredita da Laptop salvo i campi personalizzati</span>
        </div>
        {sections.map(s => (
          <div key={s.name} style={{border: '1px solid #e1e3ea', borderRadius: 6, marginBottom: 12}}>
            <div style={{display: 'flex', alignItems: 'center', gap: 8, padding: '8px 12px', background: '#f6f7fb', borderBottom: '1px solid #e1e3ea'}}>
              <Mi n="expand_more" s={18}/><b>{s.it}</b><span style={{color: '#888', fontSize: 12}}>{s.name}</span><div style={{flex: 1}}/>
              <button className="btn" style={{padding: '2px 10px'}}><Mi n="add" s={16}/>Campo</button>
            </div>
            {s.fields.map(i => (
              <div key={i} style={{display: 'flex', alignItems: 'center', gap: 10, padding: '7px 12px', borderBottom: '1px solid #f0f1f5'}}>
                <Mi n="drag_indicator" s={18}/><Mi n={fields[i].icon} s={16}/>
                <div style={{width: 170}}>{fields[i].label}<div style={{fontSize: 11, color: '#888'}}>{fields[i].name}</div></div>
                <div style={{display: 'inline-flex', border: '1px solid #cfd3dc', borderRadius: 4, overflow: 'hidden'}}>
                  {presets.map(([l, n]) => <span key={l} style={{padding: '3px 10px', background: sp(i) === n ? '#32385a' : '#fff', color: sp(i) === n ? '#fff' : '#32385a', fontWeight: 500, borderRight: '1px solid #e1e3ea'}}>{l}</span>)}
                </div>
                <b style={{width: 40, textAlign: 'right'}}>{sp(i)}/12</b>
                {custom.has(i) ? <span className="chip" style={{background: '#ffe2d5', color: '#a8400f'}}>personalizzato</span> : <span className="chip">ereditato</span>}
                {custom.has(i) && <button style={{color: '#32385a', fontSize: 12, display: 'flex', alignItems: 'center', gap: 2}}><Mi n="restart_alt" s={16}/>ripristina</button>}
                <div style={{flex: 1}}/><Mi n="delete_outline" s={18}/>
              </div>))}
          </div>))}
        <button className="btn"><Mi n="add" s={18}/>Aggiungi sezione</button>
      </div>
      <div style={{width: 230, borderLeft: '1px solid #e1e3ea', background: '#eceef3', padding: 14, flexShrink: 0}}>
        <div style={{fontSize: 11, color: '#777', letterSpacing: .5, marginBottom: 8}}>ANTEPRIMA TABLET</div>
        <div style={{background: '#fff', borderRadius: 6, padding: 8, boxShadow: '0 1px 4px rgba(0,0,0,.15)'}}>
          {sections.map(s => rowsOf(s.fields).map((row, ri) => <div key={s.name + ri} style={{display: 'grid', gridTemplateColumns: 'repeat(12,1fr)', gap: 3, marginBottom: 3}}>{row.map(i => <div key={i} style={{gridColumn: `span ${sp(i)}`, background: custom.has(i) ? '#ffd9c8' : '#d4ecf5', border: '1px solid #b9bfd0', borderRadius: 2, height: 18, fontSize: 9, padding: '2px 4px', overflow: 'hidden', whiteSpace: 'nowrap'}}>{fields[i].label}</div>)}</div>))}
        </div>
        <div style={{marginTop: 10, fontSize: 11, color: '#666'}}><span style={{display: 'inline-block', width: 10, height: 10, background: '#ffd9c8', marginRight: 4}}/>personalizzato <span style={{display: 'inline-block', width: 10, height: 10, background: '#d4ecf5', margin: '0 4px 0 8px'}}/>ereditato</div>
      </div>
    </Central>
  );
}
