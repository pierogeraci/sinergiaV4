import { BLUE, Check, Select, Btn, FolderChips, EntityFields } from "./_shared";
// Proposta 2: due colonne. Sinistra: ambito (cartelle, entità, date, stato). Destra: campi dell'entità che compaiono alla selezione.
export function Columns() {
  return <div className="ss" style={{ minHeight: "100vh", background: "#f1f5f9", padding: "28px 40px" }}>
    <div style={{ maxWidth: 1100, margin: "0 auto" }}>
      <h1 style={{ fontSize: 22, margin: "0 0 14px" }}>Ricerca</h1>
      <div style={{ background: "#fff", borderRadius: 14, border: "1px solid #e2e8f0", overflow: "hidden" }}>
        <div style={{ padding: "16px 24px", borderBottom: "1px solid #e2e8f0", color: "#94a3b8", fontSize: 16 }}>🔍 Cerca per parola chiave…</div>
        <div style={{ display: "grid", gridTemplateColumns: "380px 1fr" }}>
          <div style={{ padding: 24, display: "grid", gap: 16, borderRight: "1px solid #e2e8f0", alignContent: "start" }}>
            <Select label="Cartelle" value="Cartelle selezionate (2)" /><FolderChips /><Check label="Includi sottocartelle" on />
            <hr style={{ border: 0, borderTop: "1px solid #e2e8f0", width: "100%" }} />
            <Select label="Item" value="Tutti Items" /><Select label="Data creazione" value="In qualsiasi momento" /><Select label="Data aggiornamento" value="In qualsiasi momento" />
            <div style={{ display: "flex", gap: 20 }}><Check label="Aperto" /><Check label="Chiuso" /><Check label="Tag" on /><Check label="Asset" /></div>
          </div>
          <div style={{ padding: 24, background: "#f8fafc" }}>
            <Select label="Entità" value="Documento" />
            <div style={{ fontSize: 12, fontWeight: 700, color: BLUE, letterSpacing: .6, margin: "22px 0 12px" }}>CAMPI DI RICERCA · DOCUMENTO</div>
            <EntityFields cols={2} />
            <div style={{ fontSize: 12, color: "#94a3b8", marginTop: 16 }}>Senza entità selezionata questa area resta vuota.</div>
          </div>
        </div>
        <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, padding: "14px 24px", borderTop: "1px solid #e2e8f0", background: "#fff" }}><Btn>Azzera</Btn><Btn primary>Cerca</Btn></div>
      </div></div></div>;
}
export default Columns;
