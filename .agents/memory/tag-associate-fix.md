---
name: Il tag è una risorsa interna senza workflow
description: Perché creare un tag passando dalla creazione item generica produce un 400 con il tag comunque salvato, e come vanno trattate le entità interne
---

## La regola

Le entità interne — tag, note, allegati — non hanno un processo di workflow proprio.
La loro definizione può portare un workflow segnaposto creato dal seed, con zero nodi e
nessun container corrispondente nel motore di processo: non è utilizzabile. Vanno quindi
persistite direttamente, senza mai aprire un workflow, come già fanno note e allegati.

**Why:** il percorso di creazione item generico scrive prima su MongoDB e apre il workflow
subito dopo. Con un'entità interna il secondo passo fallisce sul container assente, ma il
documento è già scritto: il chiamante riceve un errore mentre il dato esiste. Il sintomo è
sconcertante — "errore, ma ricaricando la pagina l'elemento c'è" — e ogni nuovo tentativo
dell'utente lascia un altro duplicato orfano, privo di workflow. Passare un containerId
qualsiasi per superare il controllo sposta solo il fallimento più avanti, all'avvio del
processo.

**How to apply:** quando un'entità è una risorsa interna, non riusare la creazione item
generica e non richiedere una `ZoonEntity` tecnica. Costruisci direttamente il documento
tecnico con tenant, profilo, metadati e riferimento all'item padre, senza validazione di
schema, id del modello o workflow. Il campo che espone l'id dell'item deve contenere l'id del documento stesso:
assegna l'ObjectId in anticipo e scrivi una volta sola, perché due salvataggi in sequenza
riaprono la stessa finestra di orfani se il secondo fallisce.

La disponibilità dei tag è una caratteristica dell'entità business padre, configurata con
un checkbox accanto a note e allegati. Non è un permesso configurabile: i campi dedicati
add/remove vanno ritirati dall'Admin UI e il runtime deve derivare la capability dal flag
dell'ultima versione corrente dell'entità.

**Why:** una risorsa tecnica non deve smettere di funzionare dopo un reset solo perché manca
una definizione configurabile; inoltre il punto di configurazione deve essere unico e coerente
con note e allegati.

## Insidia collegata: forma dell'id nelle risposte

Gli id dei tag viaggiano verso il client come stringhe esadecimali e tornano indietro come
header per associare o rimuovere. Restituire l'ObjectId grezzo produce un oggetto serializzato
che il frontend non può rimandare: l'header arriva vuoto e la chiamata successiva fallisce con
un errore di header mancante che sembra un problema di validazione, non di formato.

**How to apply:** ogni punto che espone l'id di un tag deve convertirlo esplicitamente in hex,
e chi lo consuma deve accettare sia il campo storico sia quello nuovo finché entrambi circolano.
