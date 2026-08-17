---
name: EntitySyncStartupRunner - auto-sync entità engine-native al riavvio
description: Pattern per ri-sincronizzare automaticamente le entità MongoDB verso zoon-entity ad ogni riavvio di zoon-engine, senza intervento manuale.
---

# EntitySyncStartupRunner

## Regola
Ad ogni riavvio di `zoon-engine`, tutte le entità engine-native registrate su MongoDB vengono ri-sincronizzate automaticamente verso `zoon-entity` tramite un `ApplicationReadyEvent` listener.

**Why:** Prima del fix, ogni correzione al codice di sync (`SyncServiceImpl`) richiedeva un trigger manuale via `curl -X PUT http://localhost:8084/zoon-entity/sync/entity/` dopo il restart, altrimenti i fieldset e componenti delle entità engine-native restavano stale.

**How to apply:** Il runner è in `zoon-engine/.../application/startup/EntitySyncStartupRunner.java`. Usa `ZoonEntityUseCase.findAllZoonEntityModel(tenantId)` + stessa logica `buildPropertiesPayload` di `ZoonEntityListener`. Thread daemon + retry (10 × 6s) per attendere che `zoon-entity` sia disponibile. Nessuna modifica al workflow `.replit` richiesta.

## Dettagli tecnici
- Iniezione: `@RequiredArgsConstructor` per i 3 bean (`ZoonEntityUseCase`, `RestTemplateService`, `ConstEvent`); `@Value("${KEYCLOAK_REALM:master}")` per tenantId.
- `RestTemplateService.buildHeaders()` è sicuro da thread senza contesto HTTP: i check `instanceof JwtAuthenticationToken` e `instanceof ServletRequestAttributes` falliscono silenziosamente senza NPE.
- Non filtra per status: tutte le entità con `latestVersion=true` vengono sincronizzate. Task #58 propone il filtro per entità DELETED.
