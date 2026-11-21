---
name: Entità di prova ZZ-TEST via Admin API
description: Come creare tipi cartella/documento di prova visibili ad admin (e come rimuoverli); trabocchetti incontrati.
---

Entità di prova create: `zzTestFolder` (cartella, contiene sé stessa e `zzTestDoc` byReference) e `zzTestDoc`, con istanze in Mongo (`zzTestFolderInstances`, `zzTestDocInstances`). Da rimuovere dopo il collaudo della pagina Cartelle (richiesta utente): DELETE `/api/sinergiaentity/{id}?deleteInstances=true` su entrambe (id correnti da Mongo `SinergiaEntityModel`, latestVersion), poi verificare che `GET core /jcr/entities/users/profiles/` non le elenchi più.

**Sequenza che funziona (engine :8085, token da /public/local-auth/login):**
POST entity con `properties: []` (altrimenti RESOURCE_ZOON_PROPERTY_NOT_FOUND) e `id` valorizzato → POST `/{id}/property` → POST `/api/content/{id}/content` → permission, 2 action (acSave/acDelete), job, policy → POST `/api/sinergiaworkflow/{id}/workflow` (copia del workflow di `registry`, policyId dei nodi = policy nuova) → PUT entity con `defaultWorkflowId` → PUT `/deliverystatus/1`. Senza workflow la pubblicazione dà 409 MISSING_WORKFLOW.

**Why:** l'utente `admin` in locale agisce col ruolo applicativo **backOffice** (non administrator): una policy solo con ACE `administrator` dà permessi e azioni vuoti in `/new/`. Serve un ACE `backOffice` (principalValueId 6ac755f8980959629e35943c).
Cartelle compaiono in rootsAll solo con `showInClientCatalog: true`.
Creazione istanze via client-doc: GET `/{entity}/new/` (header `parentId` per i figli), poi POST `/actions/` con header `actionName=acSave` e come corpo l'INTERO oggetto restituito da new, con `data.name` valorizzato (name fuori da `data` viene ignorato) e `sinergiaParentId` = padre.
