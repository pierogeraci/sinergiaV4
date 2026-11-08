---
name: Angular basePath slash — INTERNAL_SERVER_ERROR su build locale
description: URL malformato per mancanza del / finale in BASE_PATH_BE; i path-service non lo aggiungono
---

## Regola
Tutti i `path-service` Angular concatenano direttamente:
`basePath + "api/zoonentity"` → se `basePath` non ha `/` finale → URL rotto `http://host:8085api/...`

## Come applicare
- `EnvironmentService.basePath` normalizza ora il valore (aggiunge `/` se mancante, lascia `""` invariato per ng serve con proxy)
- `builds/admin-ui/.../assets/environment/environment.json` usa `"BASE_PATH_BE": "http://localhost:8085/"` (con slash)

**Why:** su Replit `BASE_PATH_BE=""` e il proxy gestisce il routing; sulla build locale statica il browser chiama direttamente il backend e il path deve essere assoluto e corretto.

**How to apply:** il fix è già in `EnvironmentService`; per nuove build locali assicurarsi che `environment.json` abbia il `/` finale su `BASE_PATH_BE`.
