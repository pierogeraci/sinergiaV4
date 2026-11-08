---
name: Pubblicazione BPMN verificata
description: Regole di PUBLISHED per i processi BPMN su KIE (engine) e come collaudarle sul KIE locale
---
PUBLISHED solo con container riletto STARTED, processo a catalogo e istanza di prova abortita senza residui; ogni altro esito = FAILED con failureCode.

**Why:** createContainer può rispondere positivo con container FAILED/CREATING; FAILED conserva il numero versione (nessun riuso) quindi il retry non ricrea nulla.
**How to apply:** ogni modifica ai passi di pubblicazione deve mantenere la pulizia anche per chiamate KIE che terminano dopo il timeout. Dettagli: sinergia-wiki/prova-compatibilita-editor-bpmn.md.

Il timeout HTTP del client KIE deve lasciare tempo alla compilazione di un KJAR
e restare compatibile con il limite complessivo della pubblicazione.

**Why:** il default di 5 secondi ha prodotto `NoEndpointFoundException` mentre
KIE completava comunque l'avvio poco dopo; il messaggio non indicava credenziali
errate né un server spento. Prima di riprovare verificare anche i container
effettivamente creati, perché il tentativo fallito può aver lasciato un residuo.

**How to apply:** confrontare i tempi del client con i log di avvio KIE e rimuovere
soltanto i residui del proprio tentativo, mai versioni dell'utente o istanze attive.

Aperto su Rocky (rinviato dall'utente il 25/10/2026): l'installer non imposta `BPMN_MAVEN_REPOSITORY`, quindi l'engine scrive in `~/.m2` del suo utente mentre KIE legge `{root}/maven`; pubblicazione e importazione dal pacchetto falliranno finché non si allinea. Da verificare anche se i container pubblicati sopravvivono al riavvio di KIE gestito da Business Central.

## Identità del processo e ritiro (25/10/2026)
L'id del `<process>` è sempre la chiave della bozza e il name è il nome della bozza: l'editor crea `id="default"` e la tendina «Definizione» del workflow entità mostrerebbe «default» per tutti.
**Why:** l'utente non poteva scegliere una definizione diversa da default; le versioni pubblicate prima della correzione restano «default» finché non si ripubblica da una nuova bozza.
**How to apply:** chiavi senza "." finale né ".."; KIE accetta id con trattini (collaudato).

Ritiro (UNPUBLISHED): bloccato solo da workflow non chiusi di entità correnti (latestVersion=true, endDate null) e da istanze KIE attive/sospese; containerId e artefatto restano, numero mai riusato.
**Why:** scelta concordata; le versioni ritirate delle entità non devono impedire la pulizia.
**How to apply:** nei collaudi usare solo l'endpoint usage o mock: i container reali `master.sinergia.processo_*` sono dati dell'utente.

## Diagrammi mancanti nelle versioni già pubblicate
Se KIE non restituisce l'immagine, generare l'SVG dalle coordinate BPMN-DI della versione archiviata che corrisponde esattamente a container e processo. Evidenziare il nodo da KIE quando disponibile; usare il nodo del TaskSummary solo se è attivo e mappato nel diagramma della stessa versione. Fallire in modo esplicito su versione ambigua, nodo non mappabile o errore KIE non relativo all'immagine. Non riscrivere né ripubblicare il KJAR per aggiungere l'SVG.

**Why:** un KJAR pubblicato può non contenere l'SVG pur avendo BPMN-DI completo; modificare container o pacchetti attivi rischia di alterare istanze in corso.
**How to apply:** il fallback deve restare in sola lettura, legato all'identità della versione, e va verificato dalla popup Client autenticata con un'istanza reale e il nodo corrente visibile.
