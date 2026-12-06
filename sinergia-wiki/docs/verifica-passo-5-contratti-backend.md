# Passo 5 — allineamento dei contratti backend

## Modifiche coordinate

- Flag entità, gerarchia, asset/versione asset, job dei ruoli e filtri virtuali:
  nuove chiavi `sinergia*` in modelli, mapper, DTO, documenti Mongo, query,
  definizioni TypeScript, form, template e richieste delle due UI.
- Database tecnico `SinergiaEngine`, collection `SinergiaEntityModel`,
  `SinergiaEntityHierarchy`, `SinergiaApplicationRoleModel`,
  `SinergiaApplicationRoleHierarchy`; nomi delle risorse tecniche note/allegati
  allineati ai consumatori. Le collection generiche non cambiano.
- Tipi evento `Sinergia*Created/Updated/Deleted`, produttori, filtri di lettura e
  fixture dei test aggiornati insieme.
- Parametro delle regole `sinergiaSDK` e costante `SINERGIA_SDK`, inclusi sorgenti
  distribuiti e test Janino.
- Context path dei servizi `/sinergia-*`, URL inter-servizio, ambiente Client e
  relativo proxy allineati. Route Admin `api/sinergiaentity`, `api/sinergiajob`,
  `api/sinergialayout`, `api/sinergiapolicy`, `api/sinergiaworkflow` allineate ai
  controller. I percorsi fisici degli import restano quelli dei file esistenti.
- Prefisso di configurazione engine `sinergia.engine.*`, sia dichiarazioni YAML
  sia lettori Java e configurazioni di test.

## Verifiche e limiti

I test `BackendWireContractTest` serializzano i flag della risposta API e i
documenti Mongo con i converter reali, senza connettersi a un database. Verificano
la nuova grafia, l'assenza delle vecchie chiavi, i metadati `_class`, il round-trip
BSON e la chiave dei job dei ruoli usata dall'Admin. I riferimenti Client vengono
confrontati con interfacce, configurazione e costruzione dei filtri.

La suite mirata include inoltre gerarchia JSON, compilazione/caricamento delle
regole, invocazione Janino, retry degli eventi e mapper dei criteri di ricerca.
`scripts/check-backend-contracts.py` controlla i nomi nei sorgenti e confronta
le route Admin con quelle presenti nei controller; non sostituisce una prova HTTP.

Esito: build Maven dei sette servizi modificati superate, build Angular development
di entrambe le UI superate, 46 test della suite mirata senza errori. Il controllo
statico passa su 1.632 file e sui cinque prefissi delle route Admin rinominate.
Non sono test browser né una verifica completa di ogni endpoint.

**Nessuna migrazione o operazione sui database esistenti.** Non sono stati avviati
i nuovi binari sui database attuali. La verifica fisica delle collection, degli
indici e del bootstrap resta da effettuare sull'ambiente nuovo e isolato.

Gli script infrastrutturali storici, i restore e i seed del vecchio ambiente non
sono stati eseguiti né convertiti in questo passo: non sono compatibili come
bootstrap della nuova installazione. Schemi PostgreSQL, KIE, domini, logo,
directory di distribuzione e refactoring grafico restano fuori da questo passo.