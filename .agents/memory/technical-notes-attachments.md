---
name: Note e allegati tecnici
description: Regole di persistenza per note e allegati quando mancano le entità tecniche configurabili.
---

Le note e gli allegati sono risorse tecniche interne: non devono dipendere da una `ZoonEntity` configurabile o da un workflow per essere creati.

**Why:** Un reset locale può non contenere le entità tecniche `zoonNote` e `zoonAttachment`; instradare la creazione nel percorso generico produce un 404 e rende inutilizzabili entrambe le funzioni.

**How to apply:** Salvarli nelle rispettive collection tecniche, incorporare un riferimento aggiornato nell'asset list dell'item padre e propagare a ogni file allegato l'ID della risorsa, tenant e profilo prima dell'upload. I byte vanno in Mongo GridFS (`fs.files` e `fs.chunks`); nell'item resta soltanto il metadato/riferimento.

Lo storico di un’operazione su una risorsa tecnica deve recuperare i metadati dell’item padre usando la sua collection ricevuta nella richiesta, non la collection della nota o dell’allegato.

**Why:** L’ID passato allo storico è quello del Documento padre; cercarlo in `zoonNoteInstances` o `zoonAttachmentInstances` produce un `404` anche dopo che la risorsa è stata salvata correttamente.

**How to apply:** Nei percorsi che ricevono `itemId` e `collectionName` del padre, mantenere insieme quei due valori per il recupero dei dati di audit.

Un errore nel recupero o salvataggio dello storico non deve trasformare in `500` una creazione o cancellazione di nota/allegato già conclusa.

**Why:** L'audit è un effetto secondario; se l'engine o il servizio di log non è temporaneamente disponibile, la UI deve comunque ricevere l'esito dell'operazione effettuata.

**How to apply:** Eseguire il recupero dell'item padre e il salvataggio del log in modo isolato, tracciando l'errore senza rilanciarlo al chiamante dell'operazione principale.

Per il widget Asset occorre invece la configurazione dell'entità di sistema `zoonDoc`, mentre la ZoonEntity dell'item padre deve esistere e restituire i permessi `zoonNote` e `zoonAttachment`.

**Why:** `zoonDoc` fornisce alla UI le colonne/form dell'Asset; le note e gli allegati tecnici non hanno una ZoonEntity propria, ma l'item padre determina se possono essere letti, aggiunti o rimossi.

**How to apply:** Dopo un reset, non creare a mano modelli `zoonNote`/`zoonAttachment`: verificare invece il sync di `zoonDoc`, la ZoonEntity dell'entità business e le rispettive policy. I tag fanno eccezione: sono creati dal percorso SDK e richiedono una ZoonEntity `tag` pubblicata con workflow predefinito.