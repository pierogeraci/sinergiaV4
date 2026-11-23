import "./_group.css";
import { useState } from "react";
export const BLUE = "#0a4fa3";
export const Chip = ({ children, on, onClick }: any) => (
  <button onClick={onClick} style={{ padding: "6px 14px", borderRadius: 999, border: `1px solid ${on ? BLUE : "#cbd5e1"}`,
    background: on ? BLUE : "#fff", color: on ? "#fff" : "#334155", fontSize: 13 }}>{children}</button>
);
export const Check = ({ label, on = false }: any) => {
  const [v, s] = useState(on);
  return <label style={{ display: "flex", gap: 8, alignItems: "center", fontSize: 14, cursor: "pointer" }}>
    <input type="checkbox" checked={v} onChange={() => s(!v)} style={{ accentColor: BLUE, width: 16, height: 16 }} />{label}</label>;
};
export const FOLDERS = ["Contratti", "Offerte 2026", "Collaudi API", "Fatture", "HR"];
export const RESULTS = [
  ["Offerta_Adapter_HL7_Bianchi.pdf", "Offerta tecnico-economica", "Offerte 2026"],
  ["Offerta_EUTALIA_SRP_v5_Ricci.pdf", "Offerta tecnico-economica", "Offerte 2026"],
  ["Collaudo regole API 03.docx", "Verbale", "Collaudi API"],
];
export const Select = ({ label, value, w = "100%" }: any) => (
  <div style={{ width: w }}><div style={{ fontSize: 11, color: "#64748b", marginBottom: 4 }}>{label}</div>
    <div style={{ border: "1px solid #cbd5e1", borderRadius: 8, padding: "9px 12px", fontSize: 14, display: "flex", justifyContent: "space-between", background: "#fff" }}>{value}<span>▾</span></div></div>
);
export const Btn = ({ children, primary }: any) => (
  <button style={{ padding: "10px 22px", borderRadius: 8, border: primary ? 0 : "1px solid #cbd5e1", background: primary ? BLUE : "#fff", color: primary ? "#fff" : "#334155", fontWeight: 600 }}>{children}</button>
);
export const Field = ({ label, placeholder }: any) => (
  <div><div style={{ fontSize: 11, color: "#64748b", marginBottom: 4 }}>{label}</div>
    <div style={{ border: "1px solid #cbd5e1", borderRadius: 8, padding: "9px 12px", fontSize: 14, color: "#94a3b8", background: "#fff" }}>{placeholder}</div></div>
);
export const FolderChips = () => (
  <div style={{ display: "flex", gap: 6, flexWrap: "wrap", alignItems: "center" }}>
    {["Contratti", "Offerte 2026"].map(f => <span key={f} style={{ background: "#e0ecff", color: BLUE, borderRadius: 999, padding: "4px 10px", fontSize: 12 }}>📁 {f} ✕</span>)}
    <button style={{ border: "1px dashed #94a3b8", background: "none", borderRadius: 999, padding: "4px 12px", fontSize: 12 }}>+ Scegli cartelle</button>
  </div>
);
export const EntityFields = ({ cols = 3 }: any) => (
  <div style={{ display: "grid", gridTemplateColumns: `repeat(${cols},1fr)`, gap: 12 }}>
    <Field label="Nome File" placeholder="Contiene…" /><Field label="Tipo Documento" placeholder="Seleziona…" />
    <Field label="Codice Fiscale" placeholder="Contiene…" /><Field label="Nome" placeholder="Contiene…" />
    <Field label="Cognome" placeholder="Contiene…" /><Field label="Firmato" placeholder="Si / No" />
  </div>
);
