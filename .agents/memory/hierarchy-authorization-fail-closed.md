---
name: Autorizzazione fail-closed su create/move/delete della gerarchia
description: Come e dove sono stati aggiunti i controlli di permesso effettivo (addable/removable) sulle operazioni di scrittura della gerarchia a cartelle, e perché serve @Lazy ItemUseCase.
---

Il controllo di **ammissibilità del tipo** (contents byReference) risponde solo "questo tipo di
figlio è strutturalmente ammesso nel padre?", mai "questo utente può farlo?". I due controlli sono
indipendenti e vanno entrambi presenti in ogni punto di scrittura della gerarchia:

- **Creazione** (`ItemSaveService.applyHierarchyOnCreate`): dopo l'ammissibilità del tipo, verifica
  `addable` sul padre per l'utente corrente via `ItemUseCase.getEffectiveItemPermissions`.
- **Spostamento** (`ItemHierarchyMoveService.moveItem`): verifica `addable` sul nuovo padre e,
  se il nodo aveva già un padre, `removable` sul vecchio padre (altrimenti chi non può rimuovere
  un contenuto lo farebbe sparire da una cartella spostandolo altrove).
- **Cancellazione** (`ZoonSDKService.assertHierarchyDeleteRemovable`, chiamato da tutti i metodi
  `deleteItem*`): se l'item ha un padre, verifica `removable` su quel padre per il tipo dell'item.
  Item radice (senza padre) o con padre non risolvibile non sono soggetti al controllo (coerente
  con la riparazione: un nodo già orfano non deve diventare inamovibile).

**Perché `@Lazy ItemUseCase`:** `ItemService` (che implementa `ItemUseCase`) dipende a sua volta da
`ZoonSDKUseCase`. Iniettare `ItemUseCase` non-lazy in `ZoonSDKService` o in `ItemSaveService`
(che è usato da `ZoonSDKService` per il salvataggio) chiuderebbe un ciclo di dipendenze fra bean
Spring. Il progetto ha già questo pattern per `ItemValidationUseCase`/`ItemTitleUseCase` in
`ItemSaveService`/`ZoonSDKService`: stesso trattamento per `ItemUseCase`, sempre con
`@Lazy` nel metodo `@Bean` di `BeanConfig`, mai nel costruttore della classe stessa.

Fail-closed sempre: `getAddable()`/`getRemovable()` null o senza l'entry richiesta ⇒
`BusinessRuleViolationException`, mai un fallback permissivo.
