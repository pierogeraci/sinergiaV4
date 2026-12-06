# Database isolati per la verifica Sinergia

**Scopo:** preparare database nuovi e inizialmente vuoti, separati da quelli dell'applicazione in uso. Non è una migrazione e non avvia né modifica i microservizi.

Avviare dal workspace come **processo persistente**, per esempio con un comando
shell in background gestito da Replit:

```bash
bash zoon-infra/local/start-sinergia-validation-dbs.sh --serve
```

Non avviare un nuovo workflow per i database se è già attiva questa shell. Su
questo runner i processi database possono terminare al termine della shell:
il comando `--serve` deve restare in esecuzione durante le prove. Se si arresta,
rieseguirlo: riusa solo le sue directory isolate e non effettua reset.

**Capacità del runner:** quando l'intero stack di microservizi è in esecuzione,
il limite dei processi del container può impedire di tenere aperte
contemporaneamente le due istanze di verifica. Lo script controlla il margine
di PID e rifiuta l'avvio se non ne restano almeno 180; non arresta i servizi
esistenti da solo. Le directory isolate già inizializzate restano su disco.
Per riprendere la verifica occorre prima sospendere alcuni workflow applicativi
in una finestra concordata e poi rilanciare `--serve`. Un arresto della shell
di verifica **non** equivale alla cancellazione dei dati.

| Ambiente | PostgreSQL | MongoDB | Dati |
| --- | --- | --- | --- |
| Applicazione esistente | `127.0.0.1:5432/heliumdb` | `127.0.0.1:27017` | Non toccare |
| Verifica Sinergia | `127.0.0.1:55432/sinergia_validation` | `127.0.0.1:27028`, replica set `rsSinergiaValidation` | `/home/runner/services/sinergia-validation/` |

L'istanza MongoDB di verifica non contiene inizialmente database applicativi: MongoDB li materializza quando vi si scrive la prima collection. Il database PostgreSQL di verifica `sinergia_validation` non contiene inizialmente tabelle applicative. Lo script è riavviabile e **non svuota** i database dopo il primo avvio.

Lo script non usa `infrastructure-start.sh`, `db-init.sh`, seed, snapshot o restore. Non crea copie del codice né backup dei database esistenti. I servizi attualmente configurati continuano a usare le porte 5432/27017: per testare la futura applicazione rinominata occorrerà configurare *esplicitamente* le sue connessioni verso 55432/27028 e disabilitare il restore automatico nel suo avvio. Non modificare globalmente `PGPORT`, `SPRING_DATA_MONGODB_URI` o i workflow attuali per ottenere questo isolamento.

Le porte sono accessibili solo su `127.0.0.1`; PostgreSQL di verifica usa autenticazione locale `trust` come l'ambiente di sviluppo già presente. Non esporre queste istanze su Internet. La directory di verifica è distinta da `/home/runner/services/postgresql` e `/home/runner/services/mongodb`, e non è uno snapshot dei database attuali.