# Contratto dei nomi — Sinergia / CSA

**Stato:** approvato dall'utente il 30 settembre 2026.  
**Ambito:** nomi di codice e contratti per una **nuova installazione**. Questa approvazione fissa i nomi, non avvia la rinomina né autorizza la migrazione dei database esistenti.

## Regole comuni

| Forma attuale | Forma canonica | Dove si applica |
| --- | --- | --- |
| `zoon` | `sinergia` | camelCase, kebab-case, snake_case, stringhe e valori |
| `Zoon` | `Sinergia` | PascalCase, nomi di classi e collection |
| `ZOON` | `SINERGIA` | costanti, chiavi e sigle |
| `hndigee`, `HNDIGEE` | `csa`, `CSA` | namespace, group ID e identificativi controllati dal progetto |
| `zoon-*` | `sinergia-*` | moduli, artefatti, context path, cartelle, file e selettori |

Applicare la regola ai nomi che contengono il prefisso anche quando `Zoon` è nel mezzo: `UserZoonDocument` → `UserSinergiaDocument`. Non cambiare termini generici privi del vecchio nome. Non fare sostituzioni cieche: le chiavi persistite richiedono aggiornamenti coordinati a produttori, consumatori, seed e test.

## Package, classi e Maven

| Attuale | Canonico |
| --- | --- |
| `it.hndigee.zoon.*` | `it.csa.sinergia.*` |
| `it/hndigee/zoon/` | `it/csa/sinergia/` |
| `it.hndigee.zoonengine.*` | **`it.csa.sinergia.engine.*`** |
| `it/hndigee/zoonengine/` | `it/csa/sinergia/engine/` |
| `it.hndigee.zoon.zoon_utils.*` | `it.csa.sinergia.utils.*` |
| `it.hndigee.zoonclient.*` (package di test) | `it.csa.sinergia.client.*` |
| `Zoon*` / `*Zoon*` (classi e interfacce pubbliche) | `Sinergia*` / `*Sinergia*`, conservando il resto del nome |
| `ZoonSDK`, `ZoonSDKImpl` | `SinergiaSDK`, `SinergiaSDKImpl` |
| group ID Maven `it.hndigee.zoon[.suffisso]` | `it.csa.sinergia[.suffisso]`, con le eccezioni engine e utils sopra |
| group ID Maven dell'engine `it.hndigee` | `it.csa.sinergia.engine` |

Rinominare anche package nei test, import, scansione Spring/AOP, classi caricate dalle regole e percorsi dell'artefatto nella repository Maven.

## JSON, MongoDB, API ed eventi

| Attuale | Canonico |
| --- | --- |
| `zoonEntity`, `zoonDoc`, `zoonNote`, `zoonAttachment`, `zoonTag`, `zoonFolder`, `zoonType`, `zoonJobs` | `sinergiaEntity`, `sinergiaDoc`, `sinergiaNote`, `sinergiaAttachment`, `sinergiaTag`, `sinergiaFolder`, `sinergiaType`, `sinergiaJobs` |
| `zoonDocs`, `hasEmbeddedZoonDocContent` | `sinergiaDocs`, `hasEmbeddedSinergiaDocContent` |
| `zoonEntityModelId`, `zoonFileAsset`, `zoonAssetVersion` | `sinergiaEntityModelId`, `sinergiaFileAsset`, `sinergiaAssetVersion` |
| `zoonParentId`, `zoonAncestors` | `sinergiaParentId`, `sinergiaAncestors` |
| `zoonGeneralSearch`, `zoonTagSearch`, `zoonAssetSearch`, `zoonParentSearch` | `sinergiaGeneralSearch`, `sinergiaTagSearch`, `sinergiaAssetSearch`, `sinergiaParentSearch` |
| parametro delle regole `zoonSDK`, costante `ZOON_SDK` | `sinergiaSDK`, `SINERGIA_SDK` |
| `ZoonEntityCreated/Updated/Deleted` | `SinergiaEntityCreated/Updated/Deleted` |
| `ZoonApplicationRoleCreated/Updated/Deleted` | `SinergiaApplicationRoleCreated/Updated/Deleted` |

I nomi sopra comprendono campi top-level MongoDB, valori dentro `data`, flag delle entità, filtri virtuali, JSON delle API e tipi evento persistiti: mantenere identica la grafia a tutti i confini. Altri identificativi contenenti `zoon` seguono la stessa regola di forma dopo classificazione; non rinominare per somiglianza `tag`, `taggedEntity`, `asset`, `note`, `attachment` o altri nomi generici.

## Database nuovi; database esistenti intatti

| Attuale | Canonico per la creazione iniziale |
| --- | --- |
| ruolo PostgreSQL `zoon` | `sinergia` |
| schema `zoon_user_manager` | `sinergia_user_manager` |
| schema `zoon_entity` | `sinergia_entity` |
| schema `zoon_configurator` | `sinergia_configurator` |
| `zoon_user_manager.user_login` | **`sinergia_user_manager.user_login`** |
| schema alternativo `zoon_client` | **non crearlo** nella nuova installazione: `user_login` appartiene allo user manager |
| database tecnico MongoDB `ZoonEngine` | `SinergiaEngine` |
| collection `ZoonEntityModel`, `ZoonEntityHierarchy`, `ZoonApplicationRoleModel` | `SinergiaEntityModel`, `SinergiaEntityHierarchy`, `SinergiaApplicationRoleModel` |
| collection `zoonNoteInstances`, `zoonAttachmentInstances` | `sinergiaNoteInstances`, `sinergiaAttachmentInstances` |

Le altre collection dinamiche seguono il nuovo nome configurato delle rispettive entità. Aggiornare insieme definizione, query, indici e seed. `master` (tenant/database), `heliumdb`, `log_manager`, `communicator`, `fs.files` e `fs.chunks` non sono nomi da cambiare solo per questa rinomina. Non importare vecchi snapshot durante il bootstrap di un database nuovo: ripristinerebbero i vecchi identificativi. Non alterare, rinominare o cancellare schemi, collection o dati dei database esistenti.

## URL, componenti e configurazione

| Attuale | Canonico |
| --- | --- |
| `/zoon-system` | `/sinergia-system` |
| `/zoon-api`, `/zoon-client`, `/zoon-core`, `/zoon-engine`, `/zoon-entity`, `/zoon-configurator`, `/zoon-user-manager` | corrispondenti `/sinergia-*` ove usati come context path |
| Keycloak client ID `zoon-app` | `sinergia-app` nelle nuove configurazioni |
| tenant/realm di prova `zoon-dev` | `sinergia-dev` nelle nuove configurazioni |
| prefisso di proprietà `zoonengine.*` | `sinergia.engine.*` |
| chiavi i18n `ZOON_*`, selettori/stili `zoon-*` | `SINERGIA_*`, `sinergia-*` |

I nomi dei servizi, gli URL chiamati dagli altri microservizi, i proxy delle UI e gli script di avvio devono cambiare in sincronia. Non cambiare `master` o gli URL di servizi esterni che non contengono i vecchi nomi.

## KIE

| Attuale | Canonico |
| --- | --- |
| group ID KJAR `it.hndigee.zoon` | `it.csa.sinergia` |
| artifact ID `zoon-workflows` | `sinergia-workflows` |
| container `zoon-workflows_1.0.0` | `sinergia-workflows_1.0.0` |
| process ID `zoon.ApprovalProcess` | `sinergia.ApprovalProcess` |
| package BPMN `it.hndigee.zoon.workflows` | `it.csa.sinergia.workflows` |
| ID BPMN `_zoon-approval-defs` | `_sinergia-approval-defs` |

La versione KJAR `1.0.0` non cambia per effetto di questa convenzione. Provisioning, POM, BPMN, nomi nella repository Maven e riferimenti dei nuovi documenti devono concordare. Eventuali processi di test `ZoonPOC.*` o tenant di test `ZoonTenant*` seguono la regola generale, senza considerarli processi di produzione.

## Cartelle e file

| Attuale | Canonico |
| --- | --- |
| `zoon-admin-ui`, `zoon-api`, `zoon-client-ui`, `zoon-client`, `zoon-configurator`, `zoon-core`, `zoon-engine`, `zoon-entity`, `zoon-infra`, `zoon-user-manager`, `zoon-utils` | gli stessi nomi con `sinergia-` |
| `zoon-engine.wiki` | `sinergia-engine.wiki` |
| `zoon-infra/kie/zoon-kjar` | `sinergia-infra/kie/sinergia-kjar` |
| `init-zoongine.js` | `init-sinergia-engine.js` (senza conservare il refuso) |
| file, directory e asset `zoon-*`, `Zoon*`, `*zoon*`, `*hndigee*` | corrispondenti forme `sinergia` / `csa`, dopo averne verificato il contenuto |

La stessa convenzione vale per nomi di JAR, log attivi, workflow, script Windows/Replit, SVG, immagini, SCSS, sorgenti Angular e documentazione della nuova distribuzione. Rinominare un file immagine non cambia il logo raffigurato.

## Verifiche prima dell'esecuzione e criterio finale

- Prima di cambiare un contratto persistito, censire chi lo produce e chi lo consuma; per i database effettuare le prove solo su istanze nuove e vuote.
- Domini, indirizzi email, immagini con il vecchio marchio e attribuzioni legali non hanno una destinazione verificata in questa tabella: ottenere indirizzi reali e validazione dei diritti prima di sostituirli. Non inventare URL o intestazioni societarie.
- Dump, snapshot e log storici restano invariati, ma non sono sorgenti di bootstrap né devono essere inclusi nel pacchetto nuovo se il criterio di accettazione è «zero nomi precedenti». Questo documento di confronto è anch'esso materiale transitorio da archiviare fuori dal pacchetto sottoposto a quella scansione.
- Eseguire infine una scansione case-insensitive sia del contenuto sia dei percorsi nella distribuzione nuova, includendo script, regole, asset e artefatti ricompilati.