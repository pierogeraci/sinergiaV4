# Collaudo dei filtri data, TAG e ASSET nel Documentale

## Esito del 7 novembre 2026

Superati **21 casi** tramite i controlli reali della pagina Ricerca, con login
effettivo e documenti persistenti dell'installazione locale. Nessuna risposta
simulata, sessione iniettata o modifica alle autorizzazioni.

La scheda **Protocolli** contiene 32 documenti accessibili al profilo del
collaudo. Dodici documenti di prova preesistenti, identificati dal titolo
`Collaudo scorrimento - protocol -`, hanno ricevuto un tag dedicato; uno di
questi contiene anche un file di testo caricato e salvato come asset embedded.
Le fixture restano persistenti per ripetere il controllo.

| Controllo | Totale | Righe nelle pagine |
| --- | ---: | --- |
| Data creazione: qualsiasi momento | 32 | 10, 10, 10, 2 |
| Data creazione: oggi | 31 | 10, 10, 10, 1 |
| Data creazione: ieri | 0 | 0 |
| Data creazione: ultimi 7 giorni | 31 | 10, 10, 10, 1 |
| Data aggiornamento: qualsiasi momento | 32 | 10, 10, 10, 2 |
| Data aggiornamento: oggi | 31 | 10, 10, 10, 1 |
| Data aggiornamento: ieri | 0 | 0 |
| Data aggiornamento: ultimi 7 giorni | 31 | 10, 10, 10, 1 |
| Testo presente solo nel tag, TAG escluso | 0 | 0 |
| Stesso testo, TAG incluso | 12 | 10, 2 |
| Nome file presente solo nell'asset, ASSET escluso | 0 | 0 |
| Stesso nome file, ASSET incluso | 1 | 1 |
| Testo inesistente, TAG e ASSET inclusi | 0 | 0 |
| Creazione: 07/11/2026–07/11/2026 | 31 | 10, 10, 10, 1 |
| Creazione: 01/01/2000–01/01/2000 | 0 | 0 |
| Creazione: 01/01/2000–07/11/2026 | 32 | 10, 10, 10, 2 |
| Aggiornamento: 07/11/2026–07/11/2026 | 31 | 10, 10, 10, 1 |
| Aggiornamento: 01/01/2000–01/01/2000 | 0 | 0 |
| Aggiornamento: 01/01/2000–07/11/2026 | 32 | 10, 10, 10, 2 |
| TAG + ASSET + entrambe le date oggi + Miei Items, testo del tag | 12 | 10, 2 |
| TAG + ASSET + entrambe le date oggi + Miei Items, nome file | 1 | 1 |

Per ogni caso il test confronta il totale della scheda, la risposta `countOnly`
con ambito `SEARCH`, la somma delle righe effettivamente renderizzate su tutte
le pagine e gli identificativi distinti restituiti dalle richieste paginate.
Gli identificativi attesi provengono dalla lista autorizzata iniziale o dalle
fixture note, non dal conteggio sotto verifica. I preset sono confrontati con
le date dei documenti e il calendario del browser, configurato su Europe/Rome.
Conteggi e liste mantengono la stessa identità autenticata per tutta la prova.
Nessun errore JavaScript rilevato.

## Difetto corretto

Il filtro ASSET cercava i metadati dei file standalone, ma non quelli degli
asset embedded nel documento. Il caso positivo restituiva quindi zero righe
e zero come conteggio, pur essendo il file presente e leggibile.

Il motore ora espande la ricerca anche sui metadati delle liste di asset dei
contenuti embedded configurati sull'entità. I contenuti per riferimento non
sono attraversati. Conteggio e lista continuano a usare lo stesso percorso di
ricerca e il normale filtro di autorizzazione dell'item. Due test Java dedicati
coprono i percorsi standalone/embedded e le configurazioni mancanti o invalide;
sono stati eseguiti insieme ai test del mapper dei criteri.

## Ripetizione

Con i workflow locali avviati e le fixture di scorrimento presenti:

```bash
python scripts/test-search-real-documents.py
```

Il browser usa il login seed locale, oppure le variabili `SEARCH_TEST_USER`
e `SEARCH_TEST_PASSWORD` se impostate in modo sicuro. Non stampare credenziali
né token. `SEARCH_TEST_CASES` permette di selezionare i nomi dei casi tramite
espressione regolare. Il test arricchisce soltanto le fixture sopra indicate,
senza modificare definizioni, pubblicazione, policy o ACL.

Report JSON, lista iniziale e screenshot autenticato sono generati nella
directory ignorata `generated-artifacts/search-real-documents/`.

## Limiti del collaudo

Questa matrice verifica una scheda e un profilo autenticato con le sue ACL
effettive, non una matrice di ruoli diversi. Non costituisce una prova di carico,
una verifica delle singole autorizzazioni sui metadati di asset nascosti o una
verifica in produzione. I totali sono quelli del dataset locale alla data del
collaudo; nelle esecuzioni successive gli attesi vengono ricalcolati dai dati
accessibili, non fissati a questi numeri.
