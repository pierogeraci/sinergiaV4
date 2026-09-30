---
name: Keycloak dual-mode
description: Come funziona la modalità keycloak accanto a quella locale (client zoon-app, mapper, realm Admin UI)
---
- KC 26.0.7 dev su :8000 (admin/admin), avviato sempre da infrastructure-start.sh (JDK24 + -Dnet.bytebuddy.experimental=true).
- **KC26: admin-cli emette token "lightweight" SENZA claim custom** → serve un client dedicato (`zoon-app`, public, standard+direct grant) con mapper: realm (hardcoded), preferred_username, groupMembership, profile-roles, roles.
- **Why:** i servizi leggono `jwt.group-claim-name=groupMembership` e SecurityUtils.getRealmNameFromToken NPE-a senza claim `realm` (il filtro TenantConcurrentUsers li richiede su ogni richiesta).
- Config KC vive nel DB dev-file (si perde ai reset): ricreata in modo idempotente da `zoon-infra/infrastructure/keycloak-setup.sh` (dedup per claim.name; parsing id client con python — sed prende l'id sbagliato perché la risposta include i mapper).
- Admin UI: il realm era derivato dall'hostname (getTenant → "t1"); ora `REALM_KEYCLOAK` in environment.json ha precedenza. Commutazione UI: AUTH_MODE in environment.json; backend: env AUTH_MODE (workflow parametrici `${AUTH_MODE:-local}`).
