---
name: Creazione con padre esplicito (Fase 4 gerarchia a cartelle)
description: Come è implementata e verificata la creazione di un item con zoonParentId esplicito; stato reale della configurazione byReference nell'ambiente.
---

## Regola

Alla creazione (`ItemSaveService.save`, branch `item.getId() == null`), `zoonAncestors` non arriva
mai dal client: viene sempre ricalcolato server-side da `parent.zoonAncestors + [parentId]`, dopo
aver risolto il padre per fan-out sulle collection delle entità non di sistema (stesso pattern di
`ItemService.resolveHierarchyCandidateEntities`, Fase 3) e verificato che l'entità del figlio compaia
fra i `contents` con `byReference=true` del padre. Un limite di profondità configurabile
(`zoonengine.config.hierarchy.max-depth`, env `HIERARCHY_MAX_DEPTH`, default 20) blocca catene
troppo profonde. Ogni fallimento (padre non risolvibile, tipo non ammesso, profondità superata) è
fail-closed con un `BusinessRuleViolationException` ed errore dedicato — mai un fallback silenzioso
a radice.

**Why:** coerente con la validazione dell'entità già presente nello stesso metodo; un client che
manda `zoonAncestors` arbitrario non deve poter falsificare la posizione nell'albero.

**How to apply:** qualunque nuova entità che deve poter contenere figli via gerarchia a cartelle
richiede un `ZoonContent` con `byReference=true` e `content.name` = nome dell'entità figlia
ammessa, configurato sull'entità padre. Al momento della verifica (23/09/2026) **nessuna entità
reale nell'ambiente di sviluppo ha questo content configurato** (es. "Documento" non ha un content
byReference verso se stesso o altre entità) — la Fase 4 è stata verificata iniettando
temporaneamente un content di test in Mongo e rimuovendolo a fine test. Chi implementa la Fase 5
(spostamento) o la Fase 8 (client UI) deve aggiungere la configurazione reale (via Admin UI o seed)
prima di poter testare la navigazione a cartelle end-to-end.
