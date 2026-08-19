---
name: Note e allegati tecnici
description: Regole di persistenza per note e allegati quando mancano le entità tecniche configurabili.
---

Le note e gli allegati sono risorse tecniche interne: non devono dipendere da una `ZoonEntity` configurabile o da un workflow per essere creati.

**Why:** Un reset locale può non contenere le entità tecniche `zoonNote` e `zoonAttachment`; instradare la creazione nel percorso generico produce un 404 e rende inutilizzabili entrambe le funzioni.

**How to apply:** Salvarli nelle rispettive collection tecniche, incorporare un riferimento aggiornato nell'asset list dell'item padre e propagare a ogni file allegato l'ID della risorsa, tenant e profilo prima dell'upload. I byte vanno in Mongo GridFS (`fs.files` e `fs.chunks`); nell'item resta soltanto il metadato/riferimento.