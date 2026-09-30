---
name: EntitySyncStartupRunner - auto-sync entità engine-native al riavvio
description: Pattern per ri-sincronizzare automaticamente le entità MongoDB verso zoon-entity ad ogni riavvio di zoon-engine, senza intervento manuale.
---

# EntitySyncStartupRunner

## Regola
Ad ogni riavvio di `zoon-engine`, tutte le entità engine-native registrate su MongoDB vengono ri-sincronizzate automaticamente verso `zoon-entity` tramite un `ApplicationReadyEvent` listener.

**Why:** Prima del fix, ogni correzione al codice di sync (`SyncServiceImpl`) richiedeva un trigger manuale via `curl -X PUT http://localhost:8084/zoon-entity/sync/entity/` dopo il restart, altrimenti i fieldset e componenti delle entità engine-native restavano stale.

**How to apply:** Il runner è in `zoon-engine/.../application/startup/EntitySyncStartupRunner.java`. Usa `ZoonEntityUseCase.findAllZoonEntityModel(tenantId)` + stessa logica `buildPropertiesPayload` di `ZoonEntityListener`. Thread daemon + retry (10 × 6s) per attendere che `zoon-entity` sia disponibile. Nessuna modifica al workflow `.replit` richiesta.

La presenza di un'entità nelle opzioni di creazione della gerarchia non dimostra che la sua configurazione sia arrivata al servizio entità: il menu legge la definizione Mongo, mentre l'editor carica la configurazione sincronizzata in PostgreSQL. **Why:** Una definizione visibile nel menu ma assente in PostgreSQL può riportare immediatamente alla lista quando l'editor tenta di caricarla. **How to apply:** Quando il menu mostra l'opzione ma la creazione non si apre, confrontare prima le due fonti in sola lettura; non presumere che la sincronizzazione di avvio sia riuscita.

## Dettagli tecnici
- Iniezione: `@RequiredArgsConstructor` per i 3 bean (`ZoonEntityUseCase`, `RestTemplateService`, `ConstEvent`); `@Value("${KEYCLOAK_REALM:master}")` per tenantId.
- `RestTemplateService.buildHeaders()` è sicuro da thread senza contesto HTTP: i check `instanceof JwtAuthenticationToken` e `instanceof ServletRequestAttributes` falliscono silenziosamente senza NPE.
- Non filtra per status: tutte le entità con `latestVersion=true` vengono sincronizzate. Task #58 propone il filtro per entità DELETED.
