import { BLUE, Check, Select, Btn, RESULTS } from "./_shared";
// Direzione 2: pannello filtri a sinistra, risultati live a destra, sempre visibili insieme.
export function SidePanel() {
  return <div className="ss" style={{ minHeight: "100vh", background: "#f1f5f9", display: "flex" }}>
    <aside style={{ width: 320, background: "#fff", borderRight: "1px solid #e2e8f0", padding: 24, display: "flex", flexDirection: "column", gap: 18 }}>
      <h2 style={{ margin: 0, fontSize: 20 }}>Ricerca</h2>
      <div style={{ border: "1px solid #cbd5e1", borderRadius: 8, padding: "10px 12px", color: "#94a3b8" }}>🔍 Cerca…</div>
      <details open><summary style={{ fontWeight: 600, fontSize: 13, color: BLUE }}>CARTELLE</summary>
        <div style={{ display: "grid", gap: 8, marginTop: 10 }}><Select label="Ambito" value="Cartelle selezionate (2)" />
          <Check label="Includi sottocartelle" on />
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>{["Contratti", "Offerte 2026"].map(f => <span key={f} style={{ background: "#e0ecff", color: BLUE, borderRadius: 999, padding: "4px 10px", fontSize: 12 }}>📁 {f} ✕</span>)}</div></div></details>
      <details open><summary style={{ fontWeight: 600, fontSize: 13, color: BLUE }}>ENTITÀ</summary><div style={{ marginTop: 10 }}><Select label="Tipo" value="Tutte le entità" /></div></details>
      <details open><summary style={{ fontWeight: 600, fontSize: 13, color: BLUE }}>DATE E STATO</summary>
        <div style={{ display: "grid", gap: 8, marginTop: 10 }}><Select label="Creazione" value="In qualsiasi momento" /><Check label="Aperto" /><Check label="Chiuso" /><Check label="Includi Tag" on /><Check label="Includi Asset" /></div></details>
      <div style={{ marginTop: "auto", display: "flex", gap: 8 }}><Btn>Azzera</Btn><Btn primary>Cerca</Btn></div>
    </aside>
    <main style={{ flex: 1, padding: 32 }}>
      <div style={{ fontSize: 13, color: "#64748b", marginBottom: 12 }}>3 risultati · cartelle: Contratti, Offerte 2026</div>
      {RESULTS.map(r => <div key={r[0]} style={{ background: "#fff", borderRadius: 10, padding: 16, marginBottom: 10, borderLeft: `4px solid ${BLUE}` }}>
        <div style={{ fontWeight: 600 }}>{r[0]}</div><div style={{ fontSize: 13, color: "#64748b", marginTop: 4 }}>{r[1]} · 📁 {r[2]}</div></div>)}
    </main></div>;
}
export default SidePanel;
