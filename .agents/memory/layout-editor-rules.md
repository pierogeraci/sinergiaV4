---
name: Regole approvate editor layout Admin
description: Decisioni D1-D6 confermate dall'utente per l'editor visuale dei layout e la form del Client (mockup A).
---

Regole approvate (contratto Admin→Client invariato, nessuno Step 9):
- D1: il dispositivo nel Client dipende dalla larghezza della finestra (soglie Bootstrap 576/768/992).
- D2: campo non posizionato su un dispositivo = eredita dal più piccolo (non nascosto).
- D3: campi nascosti dai permessi: i seguenti scorrono, senza buchi.
- D4: contenuti, asset e strutture restano fuori dalla griglia, gestiti automaticamente.
- D5: sezioni e righe vuote non supportate: avviso al salvataggio.
- D6: un campo appartiene a una sola sezione, validato nell'Admin.

**Why:** l'utente ha confermato i default che preservano il comportamento attuale ed evitano migrazioni di schema.

**How to apply:** i prossimi step (griglia pura, store, canvas, pannello, salvataggio, allineamento planner/Client) devono rispettare queste regole; cambiarle richiede l'estensione del contratto (DTO, sync, SQL, aggiornamento Rocky). L'utente chiede gli step uno alla volta.

Nota tela: `_admin-ui.scss` dà a ogni `.cdk-drop-list` bordo tratteggiato e padding globali; nella tela vanno azzerati localmente, altrimenti le guide delle 12 colonne non si allineano.
