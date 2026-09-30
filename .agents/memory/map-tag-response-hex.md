---
name: mapTagResponse ObjectId hex
description: TagAndFavoriteService.mapTagResponse deve serializzare l'ID del tag come hex string, non come ObjectId grezzo.
---

**Regola:** In `TagAndFavoriteService.mapTagResponse`, usare `tag.getId().toHexString()` per il campo `itemId`, non `tag.getId()`.

**Why:** `tag.getId()` restituisce un `ObjectId` Java. Jackson lo serializza come oggetto `{timestamp, date, ...}`, non come stringa hex. Angular riceve un oggetto; `headers.append('tagId', tag.jcrUUID)` risulta `undefined` perché `ITag.jcrUUID` non è mai popolato dalla risposta di `getItemAllTags` (che usa `mapTagResponse`). Il `headers.append` con valore `undefined` lancia un errore client-side, `err.error` è `undefined`, `throwError(err.error)` propaga `undefined`, e `subscribe` senza error-callback stampa "ERROR undefined".

**How to apply:**
- `mapTagResponse` in `TagAndFavoriteService.java`: `tagMap.put(PROPERTY_ITEM_ID, tag.getId().toHexString())`
- Angular `ITag` interface: aggiungere `itemId?: string`
- Angular `deleteItemTag` service: `const tagId = tag.jcrUUID || (tag as any).itemId; if (!tagId) return throwError(...)`
- `throwError(err.error)` → `throwError(err)` in `deleteItemTag` catchError (quando il corpo è vuoto, `err.error` è `undefined`)
- Aggiungere error callback alla `.subscribe` di `removeItemTag` nel componente
