---
name: Admin UI e2e browser testing
description: Lezioni durevoli per testare l'admin UI Zoon da browser e cause di errori console/HTTP
---

# Admin UI e2e (browser)

- **CORS_URL** deve includere l'origin esatto dell'UI in dev (`http://localhost:5000`), altrimenti il login dal browser fallisce con 403. È env var shared; riavviare zoon-engine dopo la modifica. Evitare wildcard ampi: limitare agli origin realmente serviti.
- **Catalogo contents** (`GET /api/zoonentity/contents`) = entità con `zoonDoc:true` (anche in DRAFT). Il form entità ha un toggle "Documento (zoonDoc)" accanto a "Cercabile"; la scelta del parent lo pre-imposta (ereditarietà) ma resta modificabile. Il backend accetta zoonDoc dal DTO senza modifiche.
- **Ambiente task isolato**: manca `/home/runner/services` (JDK24, script infra) — per e2e usare mongod dal nix store (RS `rs0`, dbpath /tmp), jar prebuild con java di sistema, e workflow riconfigurati temporaneamente (limite 10: riusarne uno; ripristinare `.replit` con git checkout a fine lavoro). I processi in background NON sopravvivono tra ShellExec: usare workflow. Password utente test settabile via PUT `/zoon-user-manager/api/internal/local-auth/password` (utenti in Postgres `zoon_user_manager.ana_utn_tab`).
- **Attenzione**: mutare entità direttamente in Mongo bypassa il versioning dell'engine e può causare 500 su PUT successivi dall'UI. I flussi puliti via UI funzionano; non trarre conclusioni di bug da entità mutate a mano.
- **NG0100 (ExpressionChanged)**: causato da BehaviorSubject sottoscritti in `ngAfterViewInit`; fix = `observeOn(asyncScheduler)` nel getter del service condiviso.
- Campi obbligatori non ovvi nei form: property e content richiedono anche i placeholder IT/EN (e il widget per le property).

## Cascate di update tra entità
- Le cascate di update tra entità collegate devono avere una guardia anti-ricorsione basata su una chiave stabile (entityName), perché il versionamento genera un nuovo id ad ogni update: senza guardia, auto-referenze e cicli producono ricorsione infinita (500).
- Limite noto: nei cicli la propagazione si ferma dopo un livello; l'invariante "tutte le referenze puntano alla latest version" non è garantito (esiste follow-up).

- Il menu dell'Admin non usa `<a href>`: per provare guardie di navigazione in Playwright (build development) usare `ng.getComponent(el)._router.navigateByUrl(...)`.
  **Why:** cliccare link non trova nulla e il test non attiva il router. **How to apply:** solo con build development (`window.ng` assente in produzione).
