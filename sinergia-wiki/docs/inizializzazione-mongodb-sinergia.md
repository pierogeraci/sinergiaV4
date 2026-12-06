# MongoDB da zero — passo 7

## Contratto e confini

`SinergiaEngine` è il database **tecnico**, non un tenant. Contiene
`AssociationConfig`, `RuleConfigurationDocument`, `KieServerConfig` e
`BusinessCentralServerConfig`. I tenant conservano il loro nome, per esempio
`master`: non vengono rinominati in SinergiaEngine.

Ogni tenant contiene le definizioni `SinergiaEntityModel`,
`SinergiaEntityHierarchy`, `SinergiaApplicationRoleModel` e
`SinergiaApplicationRoleHierarchy`, le relazioni, utenti/gruppi/ruoli/profili,
regole applicative, eventi, istanze e GridFS. I nomi delle relazioni seguono
i service effettivi (`Action2Entity`, non `Action2EntityDocument`, ecc.).

Le istanze sono `<entityName>Instances`. Le risorse interne note/allegati usano
`sinergiaNoteInstances` e `sinergiaAttachmentInstances`. Non si inventa una
definizione di entità tag: i tag sono risorse tecniche gestite dall'engine.

## Avvio esplicito

Sul nuovo replica set PRIMARY, con il driver Node `mongodb` disponibile:

```text
node sinergia-infra/db/mongodb/init-sinergia-engine.js master [definizioni-nuove.json]
```

La connessione deve essere fornita esplicitamente mediante `MONGODB_URI`, usando
la configurazione sicura dell'ambiente. Non esiste un indirizzo predefinito e
la URI non viene stampata. Il parametro tenant è obbligatorio.

L'initializer controlla **entrambi i database prima di scrivere** e rifiuta
qualunque collection preesistente. Non supporta drop, restore, migrazione o
riuso parziale. Le creazioni Mongo non sono una transazione unica: in caso di
interruzione lascia il database parziale e fallisce al retry; usare una nuova
istanza vuota, senza pulizie automatiche.

Gli initializer precedenti, compreso quello Windows, sono bloccati. I dump e
snapshot storici non sono input di questo percorso e non vengono modificati.

## Definizioni e seed

Il file opzionale è un array JSON di **definizioni nuove**, non un export. Esempio:

```json
[
  {"entityName":"documento","labelSingleIT":"Documento","sinergiaDoc":true},
  {"entityName":"cartella","labelSingleIT":"Cartella","sinergiaFolder":true}
]
```

Non viene installato questo esempio automaticamente. Non vengono copiati i
vecchi dati applicativi. I metadati persistiti, gli ObjectId esportati e i
vecchi identificativi sono rifiutati; `_id` nuovi sono generati da Mongo,
`tenantId`, `_class`, versione e stato sono assegnati dall'initializer.
Le definizioni vengono create in **DRAFT**, nascoste dal catalogo: proprietà,
permessi e workflow devono essere configurati e pubblicati attraverso l'Admin.
Il formato accetta solo nomi, etichette, icona/colore e flag booleani; rifiuta
campi sconosciuti e componenti annidati privi di riferimenti costruiti dall'Admin.
Gli indici sulle istanze usano `sinergiaParentId` e `sinergiaAncestors`.

I seed tecnici di associazione tipi/widget e dei template delle regole restano
di responsabilità delle ChangeUnit Mongock correnti, già indirizzate a
`SinergiaEngine`; i template provengono dai sorgenti Java rinominati, non dai
RuleModel degli export. L'initializer non precrea le collection interne di
Mongock con indici arbitrari.

Le quattro vecchie ChangeUnit di provisioning/riparazione credenziali KIE non
sono più registrate: impostavano tenant errati e password fisse. Il provisioning
KIE è esplicito e separato; le due collection di configurazione restano vuote
finché non vengono fornite configurazioni reali per il tenant corretto.

Non si crea un finto amministratore Mongo con ID indipendenti da PostgreSQL.
Il provisioning dell'identità deve usare gli stessi riferimenti dei servizi
utente, non gli ID recuperati da snapshot.

## Verifica

`scripts/test-mongodb-install.js` usa soltanto il replica set isolato
`rsSinergiaStep7` sulla porta 27028 e controlla separazione dei database,
nomi, definizioni nuove, indici di gerarchia e GridFS, rifiuto degli export e
dei retry e assenza di modifiche a un secondo tenant dopo un rifiuto.
La prova deve partire da un'istanza vuota; non cancella dati.

Questa verifica non equivale all'avvio end-to-end dell'engine: i seed Mongock
di configurazione, la sincronizzazione PostgreSQL e KIE richiedono l'avvio
coordinato dei servizi contro i database nuovi.

## Esito delle prove

- Initializer provato su replica set nuovo e isolato, senza export.
- Separazione fisica delle collection tecniche/tenant, definizioni nuove e
  indici verificati interrogando MongoDB.
- Rifiutati metadati esportati anche annidati, identificativi precedenti,
  nomi riservati, duplicati e tipi di flag errati.
- Il retry rifiutato non modifica le definizioni; un secondo tenant resta
  intatto quando il database tecnico non è vuoto. Per aggiungere tenant a
  un'installazione esistente servirà un percorso distinto: questo è
  esclusivamente un initializer di prima installazione.
- Build engine superata e sei test Java mirati senza errori. Due dei test
  invocano le ChangeUnit reali con una porta di persistenza simulata:
  controllano sei associazioni e sette configurazioni delle regole.
  `entityaction` conserva intenzionalmente il sorgente vuoto, da scrivere
  nell'Admin; gli altri sei template sono caricati dalle risorse correnti.
- Nessun database applicativo esistente modificato; nessun restore o reset.