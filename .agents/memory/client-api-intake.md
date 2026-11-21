---
name: sinergia-client-api e intake engine
description: Decisioni e trappole del servizio di acquisizione documenti da sistemi esterni (nuovo microservizio, non sinergia-api).
---

- Il servizio deve essere un microservizio NUOVO (`sinergia-client-api`), non un'estensione di sinergia-api.
  **Why:** richiesta esplicita dell'utente. Registro chiavi e permessi separati da sinergia-api.
- Scritture solo tramite la pipeline Salva standard con i permessi del profilo di servizio; niente regole Janino, niente bypass di creatable/policy/writable/addable.
- Workflow che non parte: il documento resta, esito `CREATED_WITHOUT_WORKFLOW` (decisione utente).
- File: rifiutato se dimensione o impronta non coincidono con quanto registrato sul documento; valori mancanti = 422 (fail-closed).
- `FileService.uploadFile` restituisce l'id del file con la chiave `"Id"` (ConstResponse.ID), non `"id"`: un mock con la chiave sbagliata fa passare i test e rompe il runtime con 500.
- L'entità AssetDocument è in Bozza: risolverla con la variante "any status", come il flusso asset standard.
- `SINERGIA_ENGINE_API_URL` condivisa vale `.../ws-impl`: il client la normalizza togliendo il suffisso.
- Su Replit (limite 10 workflow) parte in background dal workflow sinergia-api tramite script con pid file in `linux/cache/client-api` (registro chiavi nello stesso posto, fuori da git).
- Profilo di servizio minimo (decisione utente): ruolo applicativo+organizzativo, utente, profilo, permesso, job solo Salva, ACE nella policy; ricetta in wiki §4.1. Nel registro chiavi `userId` = keycloakId (la notification-identity usa quello), non l'id Mongo.
- Per configurare via API senza UI: JWT admin locale firmato con la chiave in `sinergia-infra/config/local-jwt` (10 minuti), mai stampato.
- `CREATED_WITHOUT_WORKFLOW` dopo un riavvio dell'ambiente = container KIE non ricaricato, non permessi: `POST /api/bpmn-process/{id}/republish` lo ricrea.
- Rocky: servizio opzionale (come client-doc); istanze esistenti con `install-client-api.py`.

**How to apply:** prima di modificare intake o client-api rileggere la guida wiki `api-acquisizione-documenti.md`; dopo modifiche all'engine ricollaudare con curl l'attach reale, non solo i test unitari.
- Collaudo 8 documenti: script `sinergia-client-api/scripts/collaudo-8-documenti.py`, manuale in wiki `manuale-client-api-collaudo-8-documenti.md/.pdf`. Chiave `collaudo-replit` in `linux/cache/client-api/collaudo-replit.key`; login Documentale admin/Test1234!.
- Lettura/download: GET `/v1/documents/?id_documento=` e `/v1/documents/file/?id_documento=&id_file=`; l'engine rilegge via items.search (ACE+visible del profilo), asset valido solo se nella lista visibile dell'item. Le chiavi esistenti vanno ruotate con i permessi GET (GRANTABLE esplicito).
- Download = ultima versione (getMaxVersionFileByItemId, poi file legacy per id se non cancellato), mai getFileById diretto. Niente streaming per scelta utente: limite 100 MiB upload/download (413), client-api -Xmx768m; collaudato 76 MB x3 in parallelo.
