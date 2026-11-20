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
- Rocky: servizio opzionale (come client-doc); istanze esistenti con `install-client-api.py`.

**How to apply:** prima di modificare intake o client-api rileggere la guida wiki `api-acquisizione-documenti.md`; dopo modifiche all'engine ricollaudare con curl l'attach reale, non solo i test unitari.
