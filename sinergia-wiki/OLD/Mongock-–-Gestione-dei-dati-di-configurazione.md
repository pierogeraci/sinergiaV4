# Mongock – Gestione dei dati di configurazione

## Contesto architetturale
ZoonEngine utilizza **Mongock** come strumento di migrazione e inizializzazione dei dati di configurazione applicativa.

Le classi di changelog sono collocate nel package:
- `it.hndigee.zoonengine.infrastructure.changelog`

Caratteristiche principali:
- i changelog operano esclusivamente nello **Infrastructure Layer**;
- non contengono logica di business;
- inizializzano o aggiornano documenti di configurazione necessari al corretto funzionamento del sistema.

---

## Ambito di utilizzo
Mongock è utilizzato per:
- popolamento iniziale dei dati di configurazione comuni a tutti i tenant;
- popolamento di configurazioni specifiche per un tenant (es. configurazioni workflow, association, rule, ecc.);
- versionamento controllato delle configurazioni applicative.

Mongock **non** è utilizzato per:
- dati operativi di business;
- dati generati dinamicamente dall’applicazione.

---

## Struttura delle classi di changelog

Ogni classe di changelog:
- è annotata con `@ChangeUnit`;
- definisce un identificativo univoco (`id`);
- definisce un ordine di esecuzione (`order`);
- specifica l’autore (`author`);
- implementa un metodo di esecuzione (`@Execution`);
- può opzionalmente implementare un metodo di rollback (`@RollbackExecution`).

---

## Dipendenze e accesso ai dati
Le classi di changelog non accedono direttamente a MongoDB.

L’accesso ai dati avviene tramite:
- `MongoDbOutputPort<T>`

Questo garantisce:
- coerenza con l’architettura esagonale;
- riuso delle primitive di persistenza già esposte dall’Output Port;
- supporto al multi-tenancy applicativo.

---

## Pattern di implementazione

Le classi di changelog seguono un pattern uniforme:

1. Iniezione dell’`MongoDbOutputPort` tipizzato sul documento di configurazione.
2. Creazione e valorizzazione del documento di configurazione.
3. Persistenza del documento tramite Output Port, specificando:
   - database name;
   - collection name.

Il metodo di rollback, quando presente, è esplicitamente definito ma può essere lasciato vuoto se non richiesto.

---

## Esempio di ChangeUnit
Esempio di changelog per l’inizializzazione di una configurazione di associazione:

- inizializzazione di un documento `AssociationConfigDocument`;
- valorizzazione di:
  - tipo;
  - mappa valori;
  - flag di placeholder;
- persistenza nella collezione di configurazione.

Il changelog utilizza `MongoDbOutputPort` per salvare il documento nel database applicativo.

---

## Gestione del versioning
- Ogni `ChangeUnit` ha un `id` univoco.
- L’attributo `order` determina la sequenza di applicazione dei changelog.
- Mongock garantisce che ogni changelog venga eseguito una sola volta per database.

L’evoluzione delle configurazioni avviene tramite:
- aggiunta di nuove classi di changelog;
- incremento dell’`order` secondo la sequenza prevista.

---

## Relazione con il modello dati
I changelog Mongock operano su:
- documenti di configurazione definiti nel package `infrastructure.persistence.entity`.

Questi documenti:
- rappresentano configurazioni applicative;
- non sono entità di dominio;
- sono utilizzati dal Domain/Application Layer esclusivamente come input di configurazione.

---

## Vincoli architetturali
- È vietato inserire logica di business nei changelog Mongock.
- È vietato accedere direttamente a MongoDB bypassando l’`MongoDbOutputPort`.
- Ogni nuova configurazione persistita deve essere introdotta tramite un nuovo `ChangeUnit`.
