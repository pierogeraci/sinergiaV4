import { useState } from "react";
import { BLUE, Check, Select, Btn, FolderChips, Field } from "./_shared";

const Sec = ({ title, hint, children }: any) => (
  <section style={{ padding: "18px 0", borderTop: "1px solid #e4eaf1" }}>
    <div style={{ display: "flex", alignItems: "baseline", gap: 10, flexWrap: "wrap", marginBottom: 12 }}>
      <span style={{ fontSize: 11, fontWeight: 750, color: BLUE, letterSpacing: 1 }}>{title}</span>
      {hint && <span style={{ fontSize: 12, color: "#75869a" }}>{hint}</span>}
    </div>{children}
  </section>
);

export function Sections() {
  const [entity, setEntity] = useState("Documento");
  const [scope, setScope] = useState("Cartelle selezionate");
  const [foldersOpen, setFoldersOpen] = useState(false);
  const fields = entity === "Documento"
    ? ["Nome File", "Tipo Documento", "Codice Fiscale", "Nome", "Cognome", "Firmato"]
    : entity === "Fascicolo"
      ? ["Titolo", "Codice", "Stato", "Data apertura"]
      : [];
  return <div className="ss" style={{ minHeight: "100vh", background: "#edf2f7", padding: "28px clamp(16px, 4vw, 48px)", color: "#1c2b3a" }}>
    <div style={{ maxWidth: 980, margin: "0 auto" }}>
      <div style={{ display: "flex", alignItems: "center", gap: 12, marginBottom: 16 }}>
        <div style={{ width: 34, height: 34, borderRadius: 10, background: "#dceaff", color: BLUE, display: "grid", placeItems: "center", fontSize: 18 }}>⌕</div>
        <div><h1 style={{ fontSize: 22, margin: 0, letterSpacing: -.3 }}>Ricerca</h1><div style={{ color: "#75869a", fontSize: 12, marginTop: 3 }}>Imposta i criteri per trovare un documento</div></div>
      </div>
      <div style={{ background: "#fff", borderRadius: 14, padding: "8px clamp(16px, 3vw, 30px) 22px", border: "1px solid #dce4ed", boxShadow: "0 8px 24px rgba(28,43,58,.045)" }}>
        <div style={{ display: "flex", alignItems: "center", gap: 12, border: "1px solid #cbd7e4", background: "#fbfdff", borderRadius: 9, padding: "0 14px", marginTop: 16 }}>
          <span aria-hidden="true" style={{ color: BLUE, fontSize: 19 }}>⌕</span><input aria-label="Cerca per parola chiave" placeholder="Cerca per parola chiave…" style={{ flex: 1, minWidth: 0, border: 0, outline: 0, background: "transparent", padding: "13px 0", font: "inherit", fontSize: 15, color: "#24384d" }} />
        </div>
        <Sec title="FILTRI GENERALI"><div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit,minmax(190px,1fr))", gap: 14 }}>
          <Select label="Item" value="Tutti Items" /><Select label="Data creazione" value="In qualsiasi momento" /><Select label="Data aggiornamento" value="In qualsiasi momento" /></div>
          <div style={{ display: "flex", gap: 28, flexWrap: "wrap", marginTop: 14 }}>
            <div style={{ display: "flex", alignItems: "center", gap: 14, flexWrap: "wrap" }}><b style={{ fontSize: 12, color: "#536579" }}>Stato</b><Check label="Aperto" /><Check label="Chiuso" /></div>
            <div style={{ display: "flex", alignItems: "center", gap: 14, flexWrap: "wrap" }}><b style={{ fontSize: 12, color: "#536579" }}>Includi</b><Check label="Tag" on /><Check label="Asset" /></div>
          </div></Sec>
        <Sec title="CARTELLE" hint="Tutti include anche i documenti non collegati a una cartella">
          <div style={{ display: "grid", gridTemplateColumns: "minmax(190px,260px) 1fr", gap: 16, alignItems: "start" }}>
            <label style={{ display: "grid", gap: 5, fontSize: 11, color: "#64748b" }}>Ambito
              <select value={scope} onChange={e=>setScope(e.target.value)} style={{ border: "1px solid #cbd5e1", borderRadius: 8, padding: "10px 12px", background: "#fff", color: "#26384b", font: "inherit", fontSize: 14 }}><option>Tutte le cartelle</option><option>Cartelle selezionate</option></select>
            </label>
            {scope === "Cartelle selezionate" && <div style={{ paddingTop: 19, display: "flex", flexWrap: "wrap", gap: 10, alignItems: "center" }}>
              <FolderChips /><button onClick={()=>setFoldersOpen(v=>!v)} style={{ border: "1px solid #d3deea", borderRadius: 7, background: "#fff", padding: "7px 11px", color: BLUE, fontSize: 12, fontWeight: 600 }}>Modifica selezione</button>
            </div>}
          </div>
          {foldersOpen && <div style={{ display: "flex", flexWrap: "wrap", gap: 18, padding: 12, marginTop: 12, background: "#f7faff", borderRadius: 8 }}><Check label="Contratti" on /><Check label="Offerte 2026" on /><Check label="Collaudi API" /></div>}
          {scope === "Cartelle selezionate" && <div style={{ marginTop: 12 }}><Check label="Includi sottocartelle" on /></div>}
        </Sec>
        <Sec title="ENTITÀ" hint="I campi ricercabili si aggiornano in base all'entità selezionata">
          <div style={{ maxWidth: 300, marginBottom: 14 }}><label style={{ display: "grid", gap: 5, fontSize: 11, color: "#64748b" }}>Entità
            <select value={entity} onChange={e=>setEntity(e.target.value)} style={{ border: "1px solid #cbd5e1", borderRadius: 8, padding: "10px 12px", background: "#fff", color: "#26384b", font: "inherit", fontSize: 14 }}><option>Documento</option><option>Fascicolo</option><option>Tutte le entità</option></select>
          </label></div>
          {entity !== "Tutte le entità" ? <div style={{ background: "#f7f9fc", border: "1px solid #e1e8f0", borderRadius: 10, padding: "16px clamp(12px, 2vw, 20px)" }}>
            <div style={{ fontSize: 11, fontWeight: 700, color: "#66788c", marginBottom: 12 }}>CAMPI RICERCABILI · {entity.toUpperCase()}</div>
            <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit,minmax(180px,1fr))", gap: 12 }}>{fields.map(f=><Field key={f} label={f} placeholder={f === "Firmato" ? "Seleziona…" : "Inserisci un valore…"} />)}</div>
          </div> : <div style={{ padding: 14, color: "#75869a", background: "#f7f9fc", borderRadius: 8, fontSize: 13 }}>Seleziona una singola entità per visualizzarne i campi ricercabili.</div>}
        </Sec>
        <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, borderTop: "1px solid #e4eaf1", paddingTop: 18 }}><Btn>Azzera</Btn><Btn primary>Cerca</Btn></div>
      </div>
    </div>
  </div>;
}
export default Sections;
