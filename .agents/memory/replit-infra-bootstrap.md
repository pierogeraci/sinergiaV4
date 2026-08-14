---
name: Replit infra bootstrap
description: Come avviare l'ambiente Replit da zero dopo un reset (script, path, JDK24, Admin UI proxy).
---

# Replit infra bootstrap

## Regola
Ad ogni reset dell'ambiente Replit, `/home/runner/services/` è vuoto. Il workflow `infrastructure` punta a `/home/runner/services/infrastructure-start.sh` ma lo script originale è in `zoon-infra/infrastructure/infrastructure-start.sh`.

**Why:** L'ambiente Replit è effimero. Bootstrap.sh è previsto per copiare gli script e installare JDK24 automaticamente, ma non viene invocato automaticamente.

## Come avviare da zero (passi manuali finché non automatizzato — task #30)

1. Copia script infra:
   ```bash
   mkdir -p /home/runner/services
   cp /home/runner/workspace/zoon-infra/infrastructure/infrastructure-start.sh /home/runner/services/
   ```

2. Scarica JDK24 (richiede ~200MB, ~2min):
   ```bash
   mkdir -p /home/runner/services/jdk24
   curl -fsSL -o /tmp/jdk24.tar.gz \
     "https://github.com/adoptium/temurin24-binaries/releases/download/jdk-24.0.1%2B9/OpenJDK24U-jdk_x64_linux_hotspot_24.0.1_9.tar.gz"
   tar -xzf /tmp/jdk24.tar.gz --strip-components=1 -C /home/runner/services/jdk24
   ```

3. Avvia workflow in ordine:
   - `infrastructure` (MongoDB RS + KieServerConfig seed + Admin UI ng serve)
   - `log-manager`
   - `communicator`, `zoon-configurator`, `zoon-entity`, `zoon-user-manager` (parallelo)
   - `zoon-client`, `zoon-core`, `zoon-api`, `zoon-engine` (parallelo)

## Admin UI su Replit
- Servita da `ng serve` sul sorgente Angular in `/home/runner/workspace/zoon-admin-ui/`
- Usa proxy (`proxy.conf.json`): `/api/*` e `/public/*` → `http://localhost:8085` (zoon-engine)
- `BASE_PATH_BE: ""` in `environment.json` funziona perché il proxy gestisce il routing
- Su Windows invece non c'è proxy → `BASE_PATH_BE` deve essere `http://localhost:8085`

## KIE Server
- WildFly NON è installato nel Replit attuale → infra script lo salta automaticamente
- `KieServerConfig` viene seedato in MongoDB anche senza WildFly (per non bloccare engine)

**How to apply:** Prima di avviare i workflow dopo un reset, esegui i passi 1-2.
