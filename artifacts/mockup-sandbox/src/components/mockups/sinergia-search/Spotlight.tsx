import { BLUE, Chip, Check, Select, Btn, RESULTS } from "./_shared";
import { useState } from "react";
// Direzione 1: barra di ricerca grande al centro, filtri come chip che si aprono.
export function Spotlight() {
  const [scope, setScope] = useState("all");
  return <div className="ss" style={{ minHeight: "100vh", background: "#f1f5f9", padding: "56px 40px" }}>
    <div style={{ maxWidth: 860, margin: "0 auto" }}>
      <h1 style={{ fontSize: 28, margin: "0 0 20px", textAlign: "center" }}>Cosa stai cercando?</h1>
      <div style={{ background: "#fff", borderRadius: 999, padding: "14px 22px", display: "flex", alignItems: "center", gap: 12, boxShadow: "0 6px 24px rgba(15,23,42,.10)" }}>
        <span style={{ fontSize: 20 }}>🔍</span><span style={{ flex: 1, color: "#94a3b8", fontSize: 17 }}>Cerca documenti, pratiche, tag…</span>
        <button style={{ background: BLUE, color: "#fff", border: 0, borderRadius: 999, padding: "10px 26px", fontWeight: 600 }}>Cerca</button>
      </div>
      <div style={{ display: "flex", gap: 8, justifyContent: "center", margin: "18px 0", flexWrap: "wrap" }}>
        <Chip on={scope === "all"} onClick={() => setScope("all")}>Tutte le cartelle</Chip>
        <Chip on={scope === "sel"} onClick={() => setScope("sel")}>Cartelle selezionate (2)</Chip>
        <Chip>Tutte le entità</Chip><Chip>Creato: sempre</Chip><Chip>Aggiornato: sempre</Chip><Chip>Stato</Chip>
      </div>
      {scope === "sel" && <div style={{ background: "#fff", borderRadius: 16, padding: 18, marginBottom: 18, display: "flex", gap: 24 }}>
        <div style={{ flex: 1 }}><div style={{ fontSize: 12, color: "#64748b", marginBottom: 8 }}>CARTELLE</div>
          {["Contratti", "Offerte 2026", "Collaudi API"].map((f, i) => <Check key={f} label={"📁 " + f} on={i < 2} />)}</div>
        <div><div style={{ fontSize: 12, color: "#64748b", marginBottom: 8 }}>OPZIONI</div><Check label="Includi sottocartelle" on /><Check label="Includi Tag" on /><Check label="Includi Asset" /></div>
      </div>}
      <div style={{ fontSize: 12, color: "#64748b", margin: "24px 4px 8px" }}>RICERCHE RECENTI</div>
      {RESULTS.map(r => <div key={r[0]} style={{ background: "#fff", borderRadius: 12, padding: "12px 18px", marginBottom: 8, display: "flex", justifyContent: "space-between" }}><b style={{ fontWeight: 500 }}>{r[0]}</b><span style={{ color: "#64748b", fontSize: 13 }}>📁 {r[2]}</span></div>)}
    </div></div>;
}
export default Spotlight;
