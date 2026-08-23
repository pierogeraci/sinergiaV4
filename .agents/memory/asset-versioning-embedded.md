---
name: Versionamento asset embedded
description: Compatibilità del versionamento GridFS con gli asset embedded creati prima dei metadata moderni.
---

Per creare una nuova versione, cercare prima GridFS tramite `metadata.itemId`, ma se non esiste alcun risultato e l'identificativo è un ObjectId valido, usare l'ObjectId GridFS direttamente. Gli asset embedded legacy usano infatti il loro `jcrUUID` come ID GridFS e non popolano `metadata.itemId`.

**Why:** senza il fallback, l'endpoint di aggiornamento versione raggiunge correttamente l'engine ma restituisce `RESOURCE_FILE_NOT_FOUND` (404) anche quando il PDF esiste.

**How to apply:** mantenere questo comportamento in ogni percorso che calcola o recupera la versione corrente; alla prima sostituzione di un file non versionato inizializzare esplicitamente la versione a `1.0`.