# Diagnostica delle cartelle su Rocky

Lo script `sinergia-infra/linux/check-folders.py` verifica **senza modificare i database**
le istanze delle entità cartella. Non riavvia servizi, non cambia permessi e non ripara dati.
Non richiede la password nella riga di comando: usa la configurazione dell'istanza in
`/etc/sinergia/test/instance.json` e gli strumenti già installati.

## Esecuzione

Copiare `check-folders.py` sul server e, dalla directory del file, eseguire:

```bash
sudo python3 check-folders.py --instance test --entity folder \
  --out "/tmp/cartelle-test-$(date +%Y%m%d-%H%M%S).json"
```

`test` è il nome breve dell'istanza `sinergia-test`.
`--entity folder` aggiunge il tipo dal nome tecnico letterale `folder`, anche se
la sua definizione fosse assente. Il controllo comprende comunque tutti i tipi
con flag cartella nelle definizioni Mongo, anche storiche.

Servono Python 3, Node, `psql`, `runuser` e il driver MongoDB presente nella release
in `/opt/sinergia-test/release/bin/node_modules/mongodb`.
Il controllo non richiede di fermare i servizi, ma è preferibile non creare o
spostare cartelle mentre si esegue: le letture non costituiscono uno snapshot atomico.
Su database grandi può richiedere tempo.

## Cosa viene contato

Le **istanze** sono documenti MongoDB nelle collection `<nomeEntità>Instances`.
PostgreSQL **non contiene una seconda copia delle istanze**: la tabella
`sinergia_entity.ana_ent_tab` contiene le configurazioni delle entità.
Un conteggio Mongo pari a 100 e un conteggio SQL pari a 1 non indicano 99 cartelle perse.

Per ogni database Mongo applicativo lo script mostra:

- Istanze totali, attive (`endDate` assente o nullo), ritirate, radici e con padre.
- Definizioni correnti, flag cartella, stato e inclusione nel catalogo Client.
- Numero di istanze per padre e padri mancanti, ritirati, non più cartella o con tipo BSON errato.
- Incoerenze fra l'ultimo antenato e il padre, e array antenati assenti o non validi.
- Collection di istanze senza definizione corrente, anche per tipi non classificabili come cartella.
- Confronto per nome e identificativo fra definizioni Mongo correnti e configurazioni SQL.

Le definizioni storiche permettono di cercare istanze di un tipo che **prima era cartella**
e ora non lo è più. Il totale include questi tipi, separati dal flag `currentFolder`.
Il report non calcola i permessi ACE del singolo utente: una cartella fisicamente presente
può non essere visibile nel Client per stato, configurazione o autorizzazioni.
Il controllo della gerarchia non è una validazione completa di ogni antenato o dei cicli.

## Opzioni utili

Limitare il controllo a uno o più database Mongo:

```bash
sudo python3 check-folders.py --instance test --database test --database SinergiaEngine \
  --limit 0 --out /tmp/cartelle-senza-titoli.json
```

Senza `--database` vengono esaminati tutti i database applicativi dell'istanza
Mongo, per individuare dati presenti sotto un tenant diverso da quello atteso.
Il database atteso viene indicato nel riepilogo.

Il report include al massimo cinque campioni di istanze attive per tipo, con ID,
titolo, padre e data di creazione. `--limit 0` esclude i campioni e quindi i titoli
delle istanze. Il file JSON ha permessi `600`; non include credenziali, allegati o ACE,
ma può contenere nomi di entità, titoli e identificativi: condividerlo solo con persone autorizzate.
Un file già esistente non viene sovrascritto.

Uscita `0`: letture Mongo e SQL concluse, anche in presenza di anomalie nei dati.
Uscita `2`: Mongo letto ma verifica SQL fallita (non interpretare SQL come vuoto).
Uscita `1`: errore operativo; i dettagli degli strumenti vengono omessi per non esporre segreti.

## Policy degli item non risolvibili

Una cartella presente ma invisibile a tutti può dipendere dal riferimento alla
policy salvato sull'item: dopo ogni modifica dei permessi la policy cambia id,
e gli item rimasti fermi su un nodo concluso conservano il vecchio id.
Lo script `sinergia-infra/linux/check-policy-history.py` mostra, **in sola
lettura**, come l'engine corretto risolve questi riferimenti
(vedere [identità delle policy](modello-entita.md#identità-delle-policy)).
Va copiato sul server insieme a `check-policy-history.cjs`, nella stessa directory:

```bash
sudo python3 check-policy-history.py test --entity folder \
  --policy-id 6b0d632d4e1f422352d86e5b
```

`--policy-id` è facoltativo e ripetibile. Lo script legge la configurazione
dell'istanza in `/etc/sinergia/NOME/instance.json`, passa le credenziali Mongo
al programma Node solo tramite standard input e usa il driver della release.
Riporta:

- versioni dell'entità (totali, chiuse, corrente) e policy correnti con la loro chiave;
- per ogni id richiesto: in quante versioni compare e con quale nome, e come
  verrebbe risolto un item che conserva solo quell'id;
- item attivi raggruppati per riferimento di policy (id, nome, chiave, nodo),
  con l'esito: policy corrente e passaggio usato, oppure `NEGATO`.

Non stampa titoli né contenuti degli item. Uscita `0`: tutti i riferimenti si
risolvono; `1`: ci sono item con policy non risolvibile; `2`: entità assente o
errore operativo. Una policy risolta non basta per vedere l'item: servono
anche le ACE della policy per il profilo dell'utente.

## Verifica dello script

Test locali con fixture: confronto istanze/configurazioni, rilevamento padre assente,
definizione ritirata, protezione del report, errori senza segreti, sintassi del programma Mongo.
L'esecuzione sul server Rocky dell'operatore va verificata separatamente.
