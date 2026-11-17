---
name: Porte UI e build statica
description: Quale UI sta su quale porta in Replit e come rendere visibili le modifiche front-end.
---

Client UI = porta 5000 (esterna 80, anche `/admin/` montato); Admin UI = porta 4200.
Entrambe servono la `dist` statica via `serve-ui.js`, non `ng serve`.

**Why:** in passato i link sono stati scambiati; il Client mostra "WORKPLACE" dopo il login, l'Admin ha un login "Accedi" proprio.

**How to apply:** dopo una modifica a un front-end, ricostruire con `ng build --configuration development` nella cartella del progetto (nessun riavvio necessario). Test browser Admin: `sinergia-admin-ui/tests/create-action-toggle.py` come modello (login da env, PUT intercettate e annullate).

`ng build` svuota la dist per qualche secondo: prima della correzione in `serve-ui.js` un file mancante faceva cadere il server UI e con lui tutto il workflow `infrastructure` (Mongo, KIE). Ora risponde 503; se l'infrastruttura risulta FAILED dopo una build, riavviarla.

## Diagnosi di una UI apparentemente tornata indietro

La corrispondenza fra bundle servito e sorgenti correnti non dimostra che tutte
le modifiche sviluppate siano ancora nella linea corrente.

**Why:** la nuova scheda Documentale con anteprima affiancata e modalità modifica
esplicita era conservata in una linea storica diversa, mentre sorgenti e build
attivi corrispondevano entrambi alla scheda precedente.

**How to apply:** prima di escludere una regressione, cercare testi distintivi
della schermata in tutte le linee Git con `git log --all --full-history` e
ispezionare i contenuti storici. Non ripristinare intere linee per recuperare
una sola funzionalità: confrontare le dipendenze e preservare i fix successivi.
