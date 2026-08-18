---
name: KIE container tenantId mismatch
description: Perché i container KIE non appaiono in Admin UI — causa e fix applicato.
---

# KIE container tenantId mismatch

## Il problema
`KieServerTenantConfig` (changeset Mongock) salva la config KIE Server con `tenantId = "ZoonEngine"`.
In `AUTH_MODE=local` il `LocalAuthController` genera il JWT con `realm = "master"` (default).
`getRealmNameFromToken()` restituisce "master" → `KieServicesClientFactory.getClientForTenant("master")` → lookup MongoDB `tenantId = "master"` → nessun documento trovato → eccezione → lista container vuota in Admin UI.

**Why:** Il seed originale usò "ZoonEngine" come identificatore fisso senza considerare che il token locale usa il realm Keycloak ("master").

## Fix applicato
Fallback in `KieServicesClientFactory.getClientForTenant()`:
```java
workflowConfigService.findKieServerConfigByTenantId(tenantId, MASTER_DB_NAME)
    .or(() -> workflowConfigService.findKieServerConfigByTenantId("ZoonEngine", MASTER_DB_NAME))
    .orElseThrow(...)
```
Prova prima il tenantId del token, poi cade su "ZoonEngine" come default globale.

## How to apply
Qualsiasi nuovo servizio che usa `KieServicesClientFactory` eredita il fallback automaticamente.
Se si aggiunge un Mongock changeset che migra `tenantId = "ZoonEngine"` → `"master"`, rimuovere il fallback.

## File chiave
- `zoon-engine/.../infrastructure/workflow/KieServicesClientFactory.java`
- `zoon-engine/.../infrastructure/changelog/KieServerTenantConfig.java` (seed originale con "ZoonEngine")
- `zoon-engine/.../infrastructure/rest/controller/LocalAuthController.java` (realm default = "master")
