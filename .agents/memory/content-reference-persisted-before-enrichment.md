---
name: Reference persistito prima dell'arricchimento del nome
description: Il nome del contenuto può sparire sia al salvataggio iniziale sia quando si propaga una nuova versione dell'entità contenuta.
---

In `ZoonContentService.create()`/`update()`, il `ZoonContent` veniva aggiunto ai `contents` dell'entità e persistito su Mongo usando il `Reference` grezzo della richiesta (solo `contentId`, senza `name`/label). Il `Reference` arricchito con nome ed etichette risolte dall'entità target veniva costruito solo DOPO il salvataggio, sull'oggetto restituito al chiamante — quindi il documento Mongo restava con `contentName` assente per sempre, anche se la risposta HTTP mostrava il nome corretto.

**Why:** qualunque consumer che confronta per nome del content (es. `getHierarchyCreationOptions` che verifica `addable.contains(contentEntityName)`) falliva silenziosamente per contenuti byReference creati/modificati prima della fix, anche con permessi (`addableComponent`) corretti e job/policy risolti bene. Il sintomo osservabile era "Nessun elemento creabile qui" nonostante il dropdown Admin UI mostrasse l'opzione come selezionabile.

Un secondo percorso può vanificare anche il salvataggio corretto: la cascata di versionamento dell'entità contenuta sostituiva il riferimento dentro l'entità contenitore con un nuovo ID e tutti gli altri campi null. Così una versione di Archivio con `contentName` presente è tornata a non averlo dopo tre versionamenti successivi di Fascicolo.

**Why:** correggere solo la creazione/aggiornamento del contenuto ha dato un successo temporaneo; i successivi versionamenti hanno riprodotto lo stesso menu vuoto. Le versioni già salvate senza nome rimangono comunque in uso.

**How to apply:** quando si sostituisce l'ID di un riferimento, conservare nome, etichette e flag non-ID, risolvendoli dalla nuova entità se lo snapshot è incompleto. Nei percorsi gerarchici, se il nome denormalizzato è assente, risolverlo dal `contentId` con il tenant corrente e fallire chiuso se l'entità non esiste; la sola presenza di un nome non concede mai il permesso addable. Per bonificare dati esistenti tramite scrittura usare solo API legittime, mai mutazioni Mongo manuali.

Durante il versionamento, la cascata delle associazioni avviene prima del salvataggio del documento della nuova versione. I dati dell'entità in aggiornamento sono già disponibili in memoria; l'ID nuovo invece non è ancora interrogabile.

**Why:** leggere subito la nuova versione per recuperare nome/etichette ha fatto fallire l'edit dell'entità contenuta con “ZoonEntity not found”; prima dell'errore alcune associazioni erano già state scritte e sono rimaste con un riferimento orfano.

**How to apply:** propagare i metadati dall'oggetto in aggiornamento, non fare un lookup del nuovo ID nella fase precedente al save. Se si deve rendere atomico il versionamento, includere anche le scritture delle associazioni nella stessa unità di commit; una semplice gestione dell'eccezione non ripara gli orfani già creati.
