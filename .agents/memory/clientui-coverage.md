---
name: Copertura servizi Client UI
description: Esito verifica end-to-end Client UI vs microservizi (agosto 2026) e trappole nei test sintetici.
---
- I test curl "sintetici" sulle catene client→core→entity→engine danno falsi negativi: molti endpoint richiedono header specifici (limit/offset/orderBy/type come HEADER, itemId, searchType nel DTO). Il verdetto affidabile si ottiene solo passando dalla UI reale (tester Playwright su :4200).
- Gap reali confermati: GET /clients/users/profiles/items/rules/ non esiste in zoon-client (c'è solo POST /rules/) → 404 in Workplace; ricerca globale rompe lato Angular (TypeError 'path' in ZoonSearchInputComponent.searchPaged) prima ancora di chiamare il backend; POST entities/search/count assente in ConfigManagerController.
- histories/paged: log-manager ha l'endpoint ma crasha a runtime con "module java.base does not opens java.nio.charset" (riflessione Gson/JDK moderno) → serve --add-opens java.base/java.nio.charset=ALL-UNNAMED o fix libreria.
- notifications/paged: user-manager risponde 412 Precondition Failed a runtime (endpoint esiste); da approfondire lato dati/config.
- Molte sezioni "vuote" (tag, todolist, catalogo entità) sono per dati mancanti: il catalogo zoonDoc su Mongo non è mai stato seedato.
- Procedura restore ambiente collaudata: pg_restore del dump + `NODE_PATH=/tmp/mongonode/node_modules node zoon-infra/backups/restore.js` (senza NODE_PATH fallisce); ordine riavvii: infrastructure+log-manager → servizi mid → client/core/api/engine dopo il restore Mongo.
