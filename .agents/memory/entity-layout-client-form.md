---
name: Layout dell'entità nella form del Client
description: Vincoli da rispettare quando si tocca la catena layout Admin → sincronizzazione → form del Client.
---

# Layout dell'entità → form del Client

## Scheda in sola lettura nel Documentale

In `sinergia-client-ui-doc`, anche la scheda entità in sola lettura deve
organizzare i campi secondo il layout configurato nell'Admin.
Con «solo anteprima» l'utente intende questa scheda, non l'anteprima PDF/immagine.

**Why:** requisito esplicito e significato di «anteprima» chiarito dall'utente.

**How to apply:** mantenere sezioni, ordine e griglia del layout anche quando
i campi non sono modificabili, rispettando i permessi di visibilità.

Il layout effettivo è: quello associato, altrimenti il primo della lista, altrimenti
nessuno. Ogni percorso di sincronizzazione deve applicare la stessa regola.

**Why:** se due percorsi usano regole diverse, la form del Client cambia a ogni
riavvio. Con «Nessuno», anche solo riordinare la lista dei layout cambia la form
mostrata agli utenti.

**How to apply:**
- Ogni modifica a un layout deve lasciarlo nella sua posizione nella lista.
- Un valore null nel layout associato significa la scelta esplicita «Nessuno».
  Non ripristinarlo mai dal valore salvato, neanche quando cambia il tipo base.
- Il Client usa Bootstrap 5, dove `col-xs-*` non esiste. Per andare a capo come
  nell'editor servono separatori espliciti fra i campi.
- La sincronizzazione rigenera tutti i fieldset tranne «Allegato». Le modifiche
  manuali agli altri fieldset vengono perse.
- Il nome di un layout eliminato resta occupato, perché le versioni storiche
  dell'entità lo contengono ancora.

## Limiti delle colonne di sinergia-entity
Ogni valore inviato nel payload di sincronizzazione finisce in colonne strette di sinergia-entity (es. il pattern data del widget è varchar(10)). Un solo valore troppo lungo fa fallire la sync dell'intera entità e il Client resta con la form precedente, senza errori visibili lato engine.
**Why:** le proprietà di audit virtuali usavano "dd/MM/yyyy HH:mm", che bloccava la sync di tutte le entità.
**How to apply:** i pattern data sono formati Moment brevi (L, LLL, "L LT"); controllare la lunghezza delle colonne di destinazione prima di aggiungere valori al payload.

## Campi non collocati nel layout
Con un layout la form mostra solo i campi collocati: niente sezione «Dettagli» per gli altri (decisione dell'utente, 18/10/2026). «Dettagli» resta solo senza layout o se il layout non colloca alcuna proprietà; i contenuti non collocati vanno sempre in «Allegato».
**Why:** il layout esprime cosa deve vedere l'utente; i campi esclusi restano nei dati, in tabella e nella ricerca.
**How to apply:** un obbligatorio di un'azione fuori dal layout blocca il salvataggio senza che l'utente veda il campo: l'editor Admin lo segnala come avviso prima di salvare.

Campi di audit: collocabili nel layout (l'editor Admin li richiede con includeSystem; il payload del layout li risolve per id fisso o nome). Non collocati = non visibili nella form con layout.
**Why:** scelta dell'utente (18/10/2026): decide lui dove metterli o se ometterli.
**How to apply:** includeSystem resta vietato per scrittura, azioni e permessi di scrittura/aggiunta/rimozione.
