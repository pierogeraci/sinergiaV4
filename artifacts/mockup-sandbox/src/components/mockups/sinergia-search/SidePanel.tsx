import { BLUE, Check, Select, Btn } from "./_shared";
// Direzione 2: form a card per sezione in griglia a due colonne, azioni fisse in fondo.
const Card = ({ title, children }: any) => (
  <section style={{ background: "#fff", borderRadius: 12, padding: 20, border: "1px solid #e2e8f0" }}>
    <div style={{ fontSize: 12, fontWeight: 700, color: BLUE, letterSpacing: .5, marginBottom: 14 }}>{title}</div>
    <div style={{ display: "grid", gap: 12 }}>{children}</div></section>);
export function SidePanel() {
  return <div className="ss" style={{ minHeight: "100vh", background: "#f1f5f9", padding: "32px 40px" }}>
    <div style={{ maxWidth: 940, margin: "0 auto", display: "grid", gap: 16 }}>
      <h1 style={{ margin: 0, fontSize: 24 }}>Ricerca</h1>
      <div style={{ background: "#fff", borderRadius: 12, padding: "14px 18px", color: "#94a3b8", border: "1px solid #cbd5e1" }}>🔍 Cerca per parola chiave…</div>
      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 16 }}>
        <Card title="CARTELLE">
          <Select label="Ambito" value="Cartelle selezionate (2)" />
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>{["Contratti", "Offerte 2026"].map(f => <span key={f} style={{ background: "#e0ecff", color: BLUE, borderRadius: 999, padding: "4px 10px", fontSize: 12 }}>📁 {f} ✕</span>)}</div>
          <Check label="Includi sottocartelle" on />
        </Card>
        <Card title="ENTITÀ"><Select label="Tipo" value="Tutte le entità" /><Select label="Item" value="Tutti Items" /></Card>
        <Card title="DATE"><Select label="Creazione" value="In qualsiasi momento" /><Select label="Aggiornamento" value="In qualsiasi momento" /></Card>
        <Card title="STATO E INCLUSIONI"><div style={{ display: "flex", gap: 28 }}>
          <div style={{ display: "grid", gap: 8 }}><Check label="Aperto" /><Check label="Chiuso" /></div>
          <div style={{ display: "grid", gap: 8 }}><Check label="Includi Tag" on /><Check label="Includi Asset" /></div></div></Card>
      </div>
      <div style={{ display: "flex", justifyContent: "flex-end", gap: 10 }}><Btn>Azzera</Btn><Btn primary>Cerca</Btn></div>
    </div></div>;
}
export default SidePanel;
