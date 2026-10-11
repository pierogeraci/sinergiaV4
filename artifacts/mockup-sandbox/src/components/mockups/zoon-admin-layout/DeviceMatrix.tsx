import './_group.css';
import {Shell, Toolbar, Mi, fields, sections, pack, devices} from './_shared/data';

// C: matrix – fields as rows, devices as columns; edit all widths at once, with 4 live thumbnails to compare.
export function DeviceMatrix() {
  return (
    <Shell title="layoutPa" actions={<Toolbar/>}>
      <div style={{flex: 1, overflow: 'auto', padding: 18}}>
        <div style={{display: 'flex', gap: 10, marginBottom: 12, alignItems: 'center'}}>
          <div style={{display: 'flex', alignItems: 'center', gap: 6, border: '1px solid #d9dce3', borderRadius: 4, padding: '4px 8px', color: '#888', width: 220}}><Mi n="search" s={18}/>Cerca campo...</div>
          <button className="btn"><Mi n="add" s={16}/>Campo</button><button className="btn"><Mi n="add" s={16}/>Sezione</button>
          <div style={{flex: 1}}/><button className="btn"><Mi n="auto_fix_high" s={16}/>Proponi larghezze automatiche</button>
        </div>
        <table style={{width: '100%', borderCollapse: 'collapse'}}>
          <thead><tr style={{textAlign: 'left'}}>
            <th style={{padding: 8, width: 30}}/><th style={{padding: 8}}>Campo</th><th style={{padding: 8}}>Tipo</th>
            {devices.map(d => <th key={d.id} style={{padding: 8, background: d.color, textAlign: 'center'}}><Mi n={d.icon} s={16}/> {d.label}</th>)}
          </tr></thead>
          <tbody>
            {sections.map(s => [
              <tr key={s.name}><td colSpan={7} style={{padding: '10px 8px 4px', fontWeight: 500, color: '#32385a', borderBottom: '2px solid #32385a'}}><Mi n="view_agenda" s={16}/> {s.it} <span style={{color: '#888', fontWeight: 400, fontSize: 12}}>· {s.name}</span></td></tr>,
              ...s.fields.map(i => (
                <tr key={i} style={{borderBottom: '1px solid #eceef3'}}>
                  <td style={{padding: 6}}><Mi n="drag_indicator" s={18}/></td>
                  <td style={{padding: 6}}>{fields[i].label} <span className="chip">{fields[i].name}</span></td>
                  <td style={{padding: 6, color: '#777'}}>{fields[i].type}</td>
                  {devices.map(d => {
                    const v = fields[i].span[d.id];
                    return <td key={d.id} style={{padding: 6, textAlign: 'center'}}>
                      <div style={{display: 'inline-flex', alignItems: 'center', gap: 6}}>
                        <button className="btn" style={{padding: '0 6px'}}>−</button>
                        <div style={{width: 96, height: 10, background: '#e4e7f0', borderRadius: 3}}><div style={{width: `${v / 12 * 100}%`, height: 10, background: '#32385a', borderRadius: 3}}/></div>
                        <b style={{width: 18}}>{v}</b><button className="btn" style={{padding: '0 6px'}}>+</button></div></td>;
                  })}
                </tr>))])}
          </tbody>
        </table>
      </div>
      <div style={{width: 360, borderLeft: '1px solid #e1e3ea', background: '#eceef3', padding: 14, overflow: 'auto'}}>
        <div style={{fontSize: 11, color: '#777', letterSpacing: .5, marginBottom: 10}}>ANTEPRIMA SIMULTANEA</div>
        {devices.map(d => (
          <div key={d.id} style={{marginBottom: 12}}>
            <div style={{fontSize: 12, marginBottom: 4, display: 'flex', gap: 6, alignItems: 'center'}}><Mi n={d.icon} s={16}/>{d.label}</div>
            <div style={{background: '#fff', borderRadius: 4, padding: 6, width: d.id === 'mobile' ? 140 : '100%'}}>
              {sections.map(s => pack(s.fields, d.id).map((row, ri) => (
                <div key={s.name + ri} style={{display: 'grid', gridTemplateColumns: 'repeat(12,1fr)', gap: 3, marginBottom: 3}}>
                  {row.map(i => <div key={i} style={{gridColumn: `span ${fields[i].span[d.id]}`, background: d.color, border: '1px solid #b9bfd0', borderRadius: 2, height: 14, fontSize: 8, padding: '0 2px', overflow: 'hidden', whiteSpace: 'nowrap'}}>{fields[i].label}</div>)}
                </div>)))}
            </div>
          </div>))}
      </div>
    </Shell>
  );
}
