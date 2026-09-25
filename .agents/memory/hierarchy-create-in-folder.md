---
name: Creazione in gerarchia (Fase 8) — endpoint e test diretto
description: Come funziona la creazione di cartelle/entità dentro un nodo della gerarchia a cartelle (creationOptions + parentId), e come testarla via curl bypassando l'UI.
---

# Creazione in gerarchia a cartelle

## Due percorsi di creazione, due sorgenti di permesso
- **Root** (nessun padre): riusa `entityConfig.creatable` già esistente, nessun nuovo endpoint. Il bottone "+" alla radice dell'albero appare solo se l'entità sfogliata è creatable.
- **Dentro una cartella**: nuovo endpoint `GET .../hierarchy/creationOptions/{parentId}` (presente identico in zoon-engine, zoon-entity, zoon-core, zoon-client). Fail-closed: parentId inesistente o non risolvibile → lista vuota, mai errore 500.

## Propagazione del padre alla creazione
- Il flusso esistente "nuovo item" (`GET .../items/{entityType}/new/`) accetta ora un header opzionale `parentId`, propagato per tutti e 4 i layer (stesso pattern di `containerId`/`jcrUUIDOrigin`).
- In zoon-engine, `ItemService.getNewEntityCustom` si limita a "proporre" il padre: se `parentId` è un ObjectId valido lo mette su `ItemDTO.zoonParentId`, senza validarlo né scriverlo. La validazione reale (ammissibilità del content, permesso addable, profondità) avviene solo al salvataggio in `ItemSaveService.applyHierarchyOnCreate` — mai qui.

## Testare via curl bypassando l'UI (login locale)
Il login via Angular UI (`/`) fa scattare spesso il flusso "password scaduta" con reCAPTCHA che fallisce su localhost (`Localhost is not in the list of supported domains`), bloccando ogni test e2e con testing subagent. Per bypassare:
```
curl -X POST http://127.0.0.1:8083/zoon-client/authenticate/login/ \
  -H 'Content-Type: application/json' -d '{"username":"admin","password":"Test1234!"}'
```
restituisce un JWT locale valido (campo `data`) senza passare dal gate password-scaduta. Usarlo come `Authorization: Bearer <token>` per colpire gli endpoint REST direttamente.

**Attenzione ai context-path**: ogni microservizio ha un `server.servlet.context-path` in `application.yml` (es. zoon-client → `/zoon-client`) più il `@RequestMapping` del controller (es. `ItemManagerController` → `/clients/users/profiles/items`): l'URL completo è `http://127.0.0.1:<port>/<context-path><request-mapping><path>`. Sbagliare uno dei due segmenti dà 404 generico che sembra "endpoint non esiste" ma è solo un path sbagliato.

**Why:** verificare la Fase 8 (creazione in gerarchia) su ambiente Replit senza fixare prima il login UI (task tracciato separatamente) richiedeva un modo per esercitare la catena backend end-to-end.
