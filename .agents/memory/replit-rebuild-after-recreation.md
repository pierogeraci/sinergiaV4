---
name: Ricostruzione runtime Replit dopo ricreazione ambiente
description: Cosa manca dopo una ricreazione (cache runtime, npm, utente KIE, DB) e gli ostacoli incontrati nel rimetterlo in piedi.
---

Dopo la ricreazione mancano: `sinergia-infra/linux/cache` (JDK11/24, WildFly, KIE WAR), `node_modules` delle UI, dist, node_modules di `sinergia-infra`, utente WildFly e `sinergia_jbpm`.

- Runtime: `python3 sinergia-infra/linux/download-runtime.py <cache>` poi estrarre jdk11, jdk24 (strip 1), wildfly e copiare kie-server.war nei deployments.
- Utente KIE di WildFly = username/password in `SinergiaEngine.KieServerConfig` (restore Rocky: utente `sinergia`); scrivere l'hash MD5 direttamente nei properties senza stampare la password.
- `standalone/data` va creato a mano prima di `replit_kie_persistence.py prepare`, poi `install` una volta (DB attivo).
- Lock npm delle UI fuori sincrono: `npm ci` fallisce, serve `npm install`; il firewall blocca alcune versioni transitive (shell-quote, proxy-addr, piscina, vite, handlebars): tarball da registry.npmjs.org in `cache/vendor-npm` + `overrides` con path assoluto.
- `mongorestore` non esiste: ripristino BSON gz con driver Node (`sinergia-infra/node_modules/mongodb`), da `npm ci` in sinergia-infra. I DB avviati dalla shell muoiono a fine comando: usare run_in_background.

**Why:** ricostruzione completa del 20/11/2026 dopo restore del backup Rocky.
**How to apply:** farlo prima di riavviare `infrastructure`, poi i servizi uno per volta (Maven concorrente rompe la cache).
