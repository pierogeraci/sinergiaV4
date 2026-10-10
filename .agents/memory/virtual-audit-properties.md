---
name: Proprietà di audit virtuali
description: creato/modificato il/da come property di sistema virtuali, sola lettura, mai persistite
---
Le 4 property di audit hanno id fissi, sono calcolate ai confini di lettura (Admin, componenti permessi, sync Client) e mai salvate nella definizione dell'entità.
**Why:** una property reale omonima (es. reqAnalysisDoc.creationDate) esiste già; le copie reali causerebbero collisioni.
**How to apply:** property reale omonima vince; nessun Component2Permission per gli id di sistema; `?includeSystem=true` solo per la lista "leggibili" dei permessi (mai scrivibili/aggiungibili/rimovibili, né layout/azioni); non iniettarle in findById del use case (verrebbero persistite); il sync le mette nel fieldset "Dettagli".
Colonne di audit nelle liste: opt-in per entità con flag nullable `showAuditColumns` (default false, preservato in update se assente); le property virtuali ottengono tableColumn=true solo con il flag. Filtri/sort Client sui 4 nomi vanno sul campo top-level, non su `data.`.
