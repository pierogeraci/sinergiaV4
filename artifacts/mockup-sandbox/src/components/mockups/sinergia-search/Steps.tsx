import { BLUE, Chip, Check, Select, Btn } from "./_shared";
// Direzione 3: tre passi guidati (Dove, Cosa, Quando) con riepilogo dei criteri.
const Step = ({ n, title, children }: any) => (
  <section style={{ background: "#fff", borderRadius: 14, padding: 22, display: "flex", gap: 18 }}>
    <div style={{ width: 34, height: 34, borderRadius: "50%", background: BLUE, color: "#fff", display: "grid", placeItems: "center", fontWeight: 700, flex: "none" }}>{n}</div>
    <div style={{ flex: 1 }}><h3 style={{ margin: "4px 0 12px", fontSize: 16 }}>{title}</h3>{children}</div></section>);
export function Steps() {
  return <div className="ss" style={{ minHeight: "100vh", background: "#f1f5f9", padding: "40px 32px", display: "flex", gap: 24, justifyContent: "center" }}>
    <div style={{ width: 720, display: "grid", gap: 14, alignContent: "start" }}>
      <h1 style={{ margin: 0, fontSize: 26 }}>Ricerca</h1>
      <div style={{ background: "#fff", borderRadius: 14, padding: "14px 18px", color: "#94a3b8", border: `2px solid ${BLUE}` }}>🔍 Parole chiave</div>
      <Step n="1" title="Dove cercare"><div style={{ display: "flex", gap: 8, marginBottom: 12 }}><Chip>Tutto l'archivio</Chip><Chip on>Cartelle</Chip></div>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 10 }}>{["Contratti", "Offerte 2026"].map(f => <span key={f} style={{ background: "#e0ecff", color: BLUE, borderRadius: 8, padding: "6px 12px", fontSize: 13 }}>📁 {f} ✕</span>)}<button style={{ border: "1px dashed #94a3b8", background: "none", borderRadius: 8, padding: "6px 12px" }}>+ Aggiungi cartella</button></div>
        <Check label="Includi sottocartelle" on /></Step>
      <Step n="2" title="Che cosa"><div style={{ display: "flex", gap: 12 }}><Select label="Entità" value="Tutte le entità" /><div style={{ display: "grid", gap: 6, paddingTop: 16 }}><Check label="Tag" on /><Check label="Asset" /></div></div></Step>
      <Step n="3" title="Quando e stato"><div style={{ display: "flex", gap: 12 }}><Select label="Creazione" value="Sempre" /><Select label="Aggiornamento" value="Sempre" /></div>
        <div style={{ display: "flex", gap: 20, marginTop: 12 }}><Check label="Aperto" /><Check label="Chiuso" /></div></Step>
    </div>
    <aside style={{ width: 260, position: "sticky", top: 40, alignSelf: "start", background: "#0f2a47", color: "#fff", borderRadius: 14, padding: 22 }}>
      <div style={{ fontSize: 12, opacity: .7, marginBottom: 10 }}>RIEPILOGO CRITERI</div>
      {["Cartelle: 2", "Con sottocartelle", "Entità: tutte", "Tag inclusi"].map(x => <div key={x} style={{ padding: "8px 0", borderBottom: "1px solid rgba(255,255,255,.15)", fontSize: 14 }}>{x}</div>)}
      <div style={{ display: "grid", gap: 8, marginTop: 20 }}><button style={{ background: "#fff", color: BLUE, border: 0, borderRadius: 8, padding: 11, fontWeight: 700 }}>Cerca</button><button style={{ background: "none", color: "#fff", border: "1px solid rgba(255,255,255,.4)", borderRadius: 8, padding: 10 }}>Azzera</button></div>
    </aside></div>;
}
export default Steps;
