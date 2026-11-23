import { BLUE, Check, Select, Btn, FolderChips, EntityFields } from "./_shared";
// Proposta 1: stessa struttura lineare dell'attuale, ma con sezioni numerate e card, campi entità in blocco espandibile.
const Sec = ({ title, hint, children }: any) => (
  <section style={{ padding: "18px 0", borderTop: "1px solid #e2e8f0" }}>
    <div style={{ display: "flex", alignItems: "baseline", gap: 10, marginBottom: 12 }}>
      <span style={{ fontSize: 12, fontWeight: 700, color: BLUE, letterSpacing: .6 }}>{title}</span>
      {hint && <span style={{ fontSize: 12, color: "#94a3b8" }}>{hint}</span>}</div>{children}</section>);
export function Sections() {
  return <div className="ss" style={{ minHeight: "100vh", background: "#f1f5f9", padding: "28px 40px" }}>
    <div style={{ maxWidth: 900, margin: "0 auto" }}>
      <h1 style={{ fontSize: 22, margin: "0 0 14px" }}>Ricerca</h1>
      <div style={{ background: "#fff", borderRadius: 14, padding: "8px 28px 24px", border: "1px solid #e2e8f0" }}>
        <div style={{ padding: "18px 0", color: "#94a3b8", fontSize: 16 }}>🔍 Cerca per parola chiave…</div>
        <Sec title="FILTRI GENERALI"><div style={{ display: "grid", gridTemplateColumns: "1fr 1fr 1fr", gap: 14 }}>
          <Select label="Item" value="Tutti Items" /><Select label="Data creazione" value="In qualsiasi momento" /><Select label="Data aggiornamento" value="In qualsiasi momento" /></div>
          <div style={{ display: "flex", gap: 40, marginTop: 14 }}><div style={{ display: "flex", gap: 16 }}><b style={{ fontSize: 13 }}>Stato</b><Check label="Aperto" /><Check label="Chiuso" /></div>
            <div style={{ display: "flex", gap: 16 }}><b style={{ fontSize: 13 }}>Includi</b><Check label="Tag" on /><Check label="Asset" /></div></div></Sec>
        <Sec title="CARTELLE" hint="«Tutti» include anche i documenti senza cartella"><div style={{ display: "flex", gap: 14, alignItems: "flex-start" }}>
          <div style={{ width: 260 }}><Select label="Ambito" value="Cartelle selezionate (2)" /></div>
          <div style={{ paddingTop: 20 }}><FolderChips /></div></div><div style={{ marginTop: 10 }}><Check label="Includi sottocartelle" on /></div></Sec>
        <Sec title="ENTITÀ" hint="I campi ricercabili dipendono dall'entità scelta"><div style={{ width: 260, marginBottom: 14 }}><Select label="Entità" value="Documento" /></div>
          <div style={{ background: "#f8fafc", border: "1px solid #e2e8f0", borderRadius: 10, padding: 16 }}><div style={{ fontSize: 12, color: "#64748b", marginBottom: 10 }}>Campi di «Documento»</div><EntityFields /></div></Sec>
        <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, borderTop: "1px solid #e2e8f0", paddingTop: 18 }}><Btn>Azzera</Btn><Btn primary>Cerca</Btn></div>
      </div></div></div>;
}
export default Sections;
