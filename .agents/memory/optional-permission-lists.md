---
name: Liste facoltative nei permessi
description: Vincolo dei dati storici sui componenti aggiungibili e rimovibili dei permessi durante l'aggiornamento dei contenuti.
---

I permessi persistiti possono non contenere affatto le liste dei componenti aggiungibili o rimovibili. Durante il riversionamento di un contenuto, interpretare una lista assente come vuota; non invocare operazioni di collezione su un valore nullo.

**Why:** un aggiornamento del contenuto ha prodotto un errore server perché il codice attraversava la lista aggiungibile assente. Il percorso può aver già creato nuove relazioni prima di fallire, quindi il 500 non garantisce l'assenza di scritture collaterali.

**How to apply:** nelle trasformazioni dei permessi che accompagnano modifiche a contenuti, proprietà o definizioni versionate, gestire simmetricamente le liste leggibili, scrivibili, aggiungibili e rimovibili assenti; verificare anche le scritture parziali prima di ritentare un salvataggio fallito.

**Trappola collegata:** quando la trasformazione riscrive la lista sul permesso (rimozione di un componente), va passata la lista intera. Filtrarla prima per tipo di componente e poi riscriverla cancella dal permesso tutto ciò che non appartiene a quel tipo (tipicamente le proprietà). Il filtro per tipo va applicato al criterio di rimozione, non alla lista che viene salvata. Finché le liste assenti facevano fallire l'operazione, questa perdita restava latente.