import { BLUE, Chip, Check, Select, Btn, FolderChips, EntityFields } from "./_shared";
// Proposta 3: barra parole chiave + riga di filtri compatta; cartelle ed entità come blocchi affiancati, campi entità sotto.
export function Tabs() {
  return <div className="ss" style={{ minHeight: "100vh", background: "#f1f5f9", padding: "28px 40px" }}>
    <div style={{ maxWidth: 960, margin: "0 auto", display: "grid", gap: 14 }}>
      <h1 style={{ fontSize: 22, margin: 0 }}>Ricerca</h1>
      <div style={{ display: "flex", gap: 10 }}>
        <div style={{ flex: 1, background: "#fff", border: `2px solid ${BLUE}`, borderRadius: 10, padding: "12px 16px", color: "#94a3b8" }}>🔍 Cerca per parola chiave…</div>
        <Btn primary>Cerca</Btn><Btn>Azzera</Btn></div>
      <div style={{ background: "#fff", borderRadius: 12, padding: "14px 18px", border: "1px solid #e2e8f0", display: "flex", gap: 18, alignItems: "flex-end", flexWrap: "wrap" }}>
        <div style={{ width: 200 }}><Select label="Item" value="Tutti Items" /></div><div style={{ width: 200 }}><Select label="Creazione" value="Sempre" /></div><div style={{ width: 200 }}><Select label="Aggiornamento" value="Sempre" /></div>
        <div style={{ display: "flex", gap: 14, paddingBottom: 8 }}><Check label="Aperto" /><Check label="Chiuso" /><Check label="Tag" on /><Check label="Asset" /></div></div>
      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 14 }}>
        <div style={{ background: "#fff", borderRadius: 12, padding: 18, border: "1px solid #e2e8f0", display: "grid", gap: 12 }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: BLUE, letterSpacing: .6 }}>📁 CARTELLE</div>
          <div style={{ display: "flex", gap: 8 }}><Chip>Tutte</Chip><Chip on>Selezionate</Chip></div><FolderChips /><Check label="Includi sottocartelle" on /></div>
        <div style={{ background: "#fff", borderRadius: 12, padding: 18, border: "1px solid #e2e8f0", display: "grid", gap: 12, alignContent: "start" }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: BLUE, letterSpacing: .6 }}>🗂 ENTITÀ</div>
          <Select label="Tipo" value="Documento" /><div style={{ fontSize: 12, color: "#64748b" }}>Selezionata: i suoi campi compaiono qui sotto</div></div>
      </div>
      <div style={{ background: "#fff", borderRadius: 12, padding: 18, border: `1px solid ${BLUE}` }}>
        <div style={{ fontSize: 12, fontWeight: 700, color: BLUE, letterSpacing: .6, marginBottom: 12 }}>CAMPI DI «DOCUMENTO»</div><EntityFields /></div>
    </div></div>;
}
export default Tabs;
