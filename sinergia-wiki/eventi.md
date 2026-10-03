# Eventi e integrazioni

[Indice](README.md) · [Notifiche](manuale-notifiche.md)

## Pub/Sub nella JVM

Il dominio genera eventi; l'output port astrae pubblicazione;
`EventHandlerAdapter` usa `ApplicationEventPublisher`.
L'event store del tenant traccia gli eventi persistiti.
È Pub/Sub interno alla JVM, non un broker distribuito obbligatorio.
CloudEvents uniforma envelope e payload, non assicura la consegna.

La pubblicazione Spring è sincrona di default: l'asincronia
dipende dal listener e dal relativo executor/configurazione.
I contratti `SinergiaSyncEventListener` e `SinergiaAsyncEventListener`
distinguono il tipo di elaborazione, non provano un thread pool
o una coda esterna già installati.

## Due percorsi

```mermaid
sequenceDiagram
 participant D as Dominio
 participant A as EventHandlerAdapter
 participant S as EventStoreOutputPort tenant
 participant P as Spring publisher
 participant L as Listener
 D->>A: publishAndPersist(event)
 A->>A: mapping a EventDocument
 A->>S: persistenza
 A->>P: publishEvent
 P->>L: dispatch
 L->>L: deserializza, valida, elabora
 L->>S: processed oppure error
```

`publishEvent` senza persistenza pubblica soltanto: non affermare
che tutti gli eventi siano automaticamente nell'event store.
Un listener non deve inventare un record tracciato se il contratto
del produttore non lo prevede.

## Modello e listener

Evento ha ID, tipo, tenant, sorgente e dati secondo classe/envelope.
`EventDocument` è la rappresentazione persistita.
Stati concettuali: created, processed, error; consultare gli enum
prima di scrivere una query con valori letterali.

Listener nel package `domain.event.listener`:

1. riconoscere tipo/schema;
2. deserializzare con ObjectMapper;
3. verificare dati e tenant;
4. applicare caso d'uso;
5. aggiornare stato o dettaglio errore nell'event store;
6. propagare/tradurre errore coerentemente col percorso sincrono/asincrono.

Esempio strutturale non collaudato: un cambio entità produce
evento, listener sincronizza il catalogo SQL, registra l'esito.
ObjectId nel payload deve essere hex intero. Non usare
timestamp/data generati dalla serializzazione BSON automatica.

## Sincronizzazione e affidabilità

Definizioni correnti, label, proprietà e layout alimentano le
proiezioni `sinergia-entity`. Startup/eventi possono riattivare
la sincronizzazione delle entità; verificare completamento prima
di dichiarare backend pronto. Un avvio Java può precedere la
fine del catalogo.

Persistenza dell'evento non rende atomicamente riuscita una
chiamata SQL/REST. Timeout dopo una risposta remota persa può
lasciare un side effect già effettuato. Progettare idempotenza,
correlazione, retry esplicito e controllo delle versioni.
L'event store supporta diagnosi/rielaborazione progettata, non
un replay universale automatico o event sourcing degli Item.

## Diagnostica

- Nessun evento: controllare il percorso effettivo di pubblicazione.
- Evento created non elaborato: listener/scansione/configurazione async.
- Errore mapping: schema e ObjectId, non soltanto classe Java.
- Catalogo vecchio: definizione corrente, riferimento ritirato,
  esito listener e servizio destinazione.
- Duplicati: ID evento/idempotenza, retry e stato persistito.
- Divergenza tenant: contesto esplicito, mai fallback al database tecnico.

Notifica persistente ed email sono canali applicativi diversi dagli
eventi interni. Non presumere che un evento pubblichi automaticamente
una notifica in tutte le caselle.