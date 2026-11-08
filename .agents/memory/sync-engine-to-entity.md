---
name: Sync engine→entity per entità engine-native
description: Fix per la propagazione di creatable dall'engine a PostgreSQL per entità create solo nel motore (non JCR)
---

# Sync engine→entity per entità engine-native

## Problema originale
L'engine invia un evento `PUT /sync/entity/` a `zoon-entity` quando salva un'entità.
Per entità engine-native (es. "Documento"), il JCR non le conosce → `mapEntity()` fallisce
alla prima chiamata (`jcrGetConfigurationService.getEntity()` → 500).

## Root causes identificate (3)

### 1. URL errato nell'engine (context path mancante)
`ConstEvent.getUrlEntityZoonEntity()` costruisce `hostEntity + "/sync/entity/"`.
`hostEntity` era `http://localhost:8084` ma `zoon-entity` ha context path `/zoon-entity`.
**Fix**: `MICROSERVICE_ENTITY_URL=http://localhost:8084/zoon-entity` nel workflow `zoon-engine` di `.replit`.
**Attenzione**: NON aggiornare il global `[userenv.shared]` né il workflow `zoon-core` — quei servizi
includono già `/zoon-entity` nei loro `ConstantsUrl` e il base URL deve restare senza context path.

### 2. mapEntity fallisce per entità engine-native
`mapEntity()` chiama `jcrGetConfigurationService.getEntity("Documento")` →
`GET /ws-impl/entity-types/Documento` sull'engine → 500 (JCR non conosce l'entità).
**Fix**: Wrap `mapEntity()` in try-catch in `syncZoonEntityCustom()`. Fallback: se entità esiste in PG → aggiorna solo `flg_cre`; se non esiste → crea riga minimale con `createMinimalEngineEntity()`.

### 3. frameworkServerConfig null (sync asincrono da engine)
Il `RequestFilter` in `zoon-entity` legge un header `FrameworkServerConfigDTO` (base64-encoded JSON)
per popolare il `RequestContext`. L'engine, essendo asincrono, non invia questo header.
`syncZoonEntityCustom()` faceva NPE su `frameworkServerConfig.getIdOrganization()`.
**Fix**: Null-check su `frameworkServerConfig`; se null, usa `idOrganization=1L` (fallback single-tenant).
Comportamento documentato: valido solo per deployment single-tenant.

## Comportamento dopo il fix
```
SYNC PUT /zoon-entity/sync/entity/ 
  body: {entityId, entityType, creatable}
  header: ID_ORGANIZATION: master

→ frameworkServerConfig null → idOrganization=1L (fallback)
→ mapEntity throws (JCR) → catch → entità già in PG → salto creazione
→ entityService.getEntityByNameAndIdOwner("Documento", 1) → found
→ entity.setCreatable("1") → entityService.saveEntity(entity)
```

## Stato dati verificato
- PostgreSQL `ana_ent_tab` ha "Documento" con `flg_cre='1'` ✓
- MongoDB "Documento" ha `creatable: true` ✓
- API `/clients/users/profiles/entities/config/` restituisce `"creatable":"1"` ✓
- Client UI template controlla `entityConfig?.creatable === '1'` ✓

## Fieldset "Dettagli" per entità engine-native (form Crea documento)
- Il sync standard non popola mai fieldset/componenti per entità engine-native (JCR `/ws-impl/entity-types/{x}` non esiste nell'engine).
- **Fix**: l'engine (`ZoonEntityListener`) include `properties` nel body del sync (name, labelIt/En, placeholderIt/En, type/widget lowercase); `SyncServiceImpl.syncEngineEntityComponents` ricostruisce idempotente fieldset "Dettagli" + EntityComponent/FormConfig/Widget in PG.
- **Trappola stub Multilingual**: `toString()` dello stub zoon-utils restituiva `Map.toString()` (`{it=Titolo,...}`) invece di JSON → zoon-core falliva il parse della risposta entity con JsonParseException. Fix nello stub: toString serializza JSON con escaping e `mapFromJsonString` usa un parser reale (virgole/escape/unicode nel valore non corrompono più il round-trip — verificato con test round-trip). Dopo modifiche a zoon-utils: `mvn install` + riavvio dei servizi consumatori (rebuild al restart).
- **Dispatch eventi engine (RISOLTO)**: il sync runtime non partiva per 3 cause: (1) `ZoonEntityListener` non era registrato come bean Spring (nessun `@Component` né bean in BeanConfig) → `@EventListener` mai attivo; (2) `ConstEvent` usava `@Value("microservice.entity")` letterale invece di `${microservice.entity}` → URL non assoluto; (3) il listener castava `CloudEventData` a `JsonParser` (i dati sono byte JSON) → ClassCastException. Fix: bean in BeanConfig + `${...}` + `readValue(data.toBytes(), ...)` con JavaTimeModule/Jdk8Module e FAIL_ON_UNKNOWN_PROPERTIES=false. Verificato: PUT /api/zoonentity/{id} → sync su zoon-entity entro ~1s, evento PROCESSED. Nota: NON esiste alcun replay eventi a startup nell'engine; gli altri listener (User/Group/Role/ApplicationRole) hanno gli stessi bug (non-bean + cast) e restano inattivi.
- **Colonne tabella (tableColumn)**: il percorso engine-native non creava mai `EntityComponentTableConfig` (`cfz_lis_dto_tab` vuota → nessuna colonna nel Client UI anche con flag attivo in Admin). Fix: il listener engine include `tableColumn`/`sortable` nel payload properties e `syncEngineEntityComponents` crea la table config (flg_ent_tab=1, visible=1, hidden=0) collegandola al componente. Per ri-sincronizzare basta un PUT no-op sull'entità via API engine.
- Test sintetici: `/clients/users/profiles/entities/config/` richiede header `entityTypes` (oltre a Authorization e ID_ORGANIZATION).
- L'update engine versiona i documenti: l'id attivo di un'entità cambia dopo ogni PUT (cercare `endDate:null` più recente o `ZoonEntityHierarchy.entityId`); id vecchi danno 404.

## File modificati
- `.replit` — engine workflow: `MICROSERVICE_ENTITY_URL=http://localhost:8084/zoon-entity`
- `SyncServiceImpl.java` — `syncZoonEntityCustom()`: null-check frameworkServerConfig + try-catch mapEntity + createMinimalEngineEntity()
