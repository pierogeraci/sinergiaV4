---
name: Admin UI e2e browser testing
description: Lezioni durevoli per testare l'admin UI Zoon da browser e cause di errori console/HTTP
---

# Admin UI e2e (browser)

- **CORS_URL** deve includere l'origin esatto dell'UI in dev (`http://localhost:5000`), altrimenti il login dal browser fallisce con 403. È env var shared; riavviare zoon-engine dopo la modifica. Evitare wildcard ampi: limitare agli origin realmente serviti.
- **Catalogo contents** (`GET /api/zoonentity/contents`) = entità con `zoonDoc:true`. L'UI non ha toggle zoonDoc: viene solo ereditato dal parent, quindi la prima entità zoonDoc richiede un seed lato dati.
- **Attenzione**: mutare entità direttamente in Mongo bypassa il versioning dell'engine e può causare 500 su PUT successivi dall'UI. I flussi puliti via UI funzionano; non trarre conclusioni di bug da entità mutate a mano.
- **NG0100 (ExpressionChanged)**: causato da BehaviorSubject sottoscritti in `ngAfterViewInit`; fix = `observeOn(asyncScheduler)` nel getter del service condiviso.
- Campi obbligatori non ovvi nei form: property e content richiedono anche i placeholder IT/EN (e il widget per le property).
