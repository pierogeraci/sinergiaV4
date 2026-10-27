---
name: Avvio workflow Maven
description: Verificare la disponibilità reale dei microservizi dopo un restart di workflow che esegue Maven prima del server.
---

## Regola
Per i workflow dei microservizi che compilano con Maven prima di avviare Java, un restart segnalato come riuscito può ancora lasciare il server senza porta aperta: è partito il comando, ma Maven sta compilando. Attendere la porta del servizio e, se rilevante, il completamento dei job asincroni di avvio prima di dichiarare la verifica conclusa.

**Why:** Un restart ha riportato successo mentre il processo Maven era ancora attivo; il server Java e la sincronizzazione automatica sono diventati disponibili solo dopo.

**How to apply:** Dopo il restart del servizio, controllare la risposta HTTP sulla porta effettiva e i log del job atteso. Non ripetere subito il restart solo perché il primo controllo della porta fallisce.

## Avvio a freddo dell'infrastruttura Replit

Preparare separatamente le build delle UI prima di un avvio che deve anche
eseguire un recupero autorizzato e caricare KIE. Il timeout della preview include
tutto il lavoro precedente all'apertura della porta, non soltanto il server UI.

**Why:** la somma di verifica/ripristino, compilazioni Angular a freddo e avvio
WildFly ha superato il tempo di disponibilità della preview, facendo terminare
l'intera infrastruttura anche dopo un ripristino riuscito.

**How to apply:** se l'avvio va in timeout, verificare prima l'esito del recupero
e il consumo dell'autorizzazione; non riarmarlo. Preparare le UI con comandi
una tantum e riavviare il workflow soltanto dopo aver identificato la causa.
Per i prerequisiti Maven dopo una ricreazione, seguire
[Bootstrap Replit](replit-infra-bootstrap.md).

## Cache Maven condivisa a freddo

Evitare build Maven concorrenti dei microservizi quando devono scaricare gli
stessi artefatti mancanti nella cache condivisa.

**Why:** due build hanno conteso il medesimo file temporaneo `.pom.part`;
una è fallita con «No such file or directory» pur senza difetti nelle dipendenze.
Il workflow appariva avviato ma il servizio non è mai arrivato ad aprire la porta.

**How to apply:** se il download fallisce per un file `.part` scomparso,
attendere la fine delle altre build e riavviare soltanto quella fallita;
non cambiare versioni o repository Maven per questo errore.