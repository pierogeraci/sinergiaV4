# 1.4 Tecnologie e Stack Tecnologico

## 1.4.1 Scopo
Questa sezione descrive lo stack tecnologico utilizzato da ZoonEngine nelle sue componenti applicative, infrastrutturali e operative, illustrando le scelte tecniche adottate in relazione al modello low-code, alla natura dinamica del dominio e alla necessaria continuità con l’ecosistema Zoon esistente.

## 1.4.2 Runtime applicativo
ZoonEngine utilizza Java e Spring Boot come fondamento del runtime applicativo. Spring viene impiegato in modo controllato, principalmente come contenitore IoC e per l’esposizione dei controller REST, la gestione degli eventi applicativi, la configurazione dei componenti infrastrutturali e la sicurezza.

L’architettura mantiene il dominio completamente separato da Spring grazie all’uso rigoroso di input port e output port.  
Il runtime integra inoltre un motore Java dinamico basato su **Janino**, che permette di compilare ed eseguire codice Java a runtime. Questo componente è essenziale per l’esecuzione delle regole configurate e per l’approccio low-code, grazie all’integrazione con **ZoonSDK**, che consente alle regole di interagire in modo controllato con il dominio e i servizi applicativi.

## 1.4.3 Persistenza dati
La persistenza principale è affidata a **MongoDB**, scelta coerente con la natura low-code e dinamica del dominio. Poiché i modelli applicativi (entità, proprietà, workflow, contenuti, policy) sono configurati dall’amministratore e possono variare nel tempo, MongoDB fornisce:

- supporto naturale a modelli dati eterogenei,  
- evoluzione dello schema senza migrazioni intrusive,  
- creazione a runtime di indici specifici per ottimizzare le ricerche,  
- gestione efficiente di proprietà variabili e strutture ad albero.

La persistenza viene gestita tramite adapter dedicati (MongoDbAdapter, MongoDbFileManagementAdapter), che implementano gli output port dell’application layer.  
Documenti specifici, come `ZoonEntityDocument`, `JbpmServerConfigDocument` e `RuleConfigurationDocument`, rappresentano la versione persistita dei modelli del dominio.

Le migrazioni di configurazione iniziale sono eseguite con **Mongock**, attraverso change unit che popolano configurazioni essenziali per il dominio, i workflow, l’IDM (Keycloak), il motore regole e i servizi esterni correlati.

## 1.4.4 Gestione file e contenuti
ZoonEngine utilizza **GridFS** come storage per i contenuti binari. L’adapter `MongoDbFileManagementAdapter` incapsula tutta la logica operativa, supportando:

- versionamento dei file,  
- metadatazione estesa,  
- generazione di thumbnail a runtime per i formati supportati,  
- soft delete,  
- criteri avanzati di ricerca basati sui metadati.

Il sistema garantisce così una gestione dei contenuti coerente con il resto del modello low-code e totalmente indipendente dalla struttura dei documenti applicativi.

## 1.4.5 Identity Management
L’integrazione con **Keycloak** è realizzata tramite un adapter dedicato che incapsula operazioni di:

- creazione utente,  
- gestione gruppi e ruoli,  
- aggiornamento credenziali,  
- cancellazioni e ricerche,  
- propagazione dei profili.

Le configurazioni dei client Keycloak vengono caricate dinamicamente dal database tramite una factory dedicata.  
Utility interne gestiscono token, profilo utente e contesto di sicurezza, permettendo all’application layer di lavorare con un modello astratto e indipendente dalla tecnologia IDM.

## 1.4.6 Motore Workflow
Per la gestione dei processi e dei workflow applicativi, ZoonEngine integra **Business Central** e **KIE Server (JBPM)**. Le configurazioni dei server vengono archiviate e caricate dal database, mentre le operazioni (creazione utenti workflow, avvio processi, interrogazioni) avvengono tramite adapter REST dedicati.

Il workflow influenza in modo diretto permessi, proprietà e azioni disponibili sul dominio, costituendo uno dei pilastri centrali del modello low-code.

## 1.4.7 Eventi applicativi
ZoonEngine utilizza l’infrastruttura di **Spring Event Publisher** come sistema di Pub/Sub interno per la propagazione degli eventi applicativi generati dal dominio.

I listener di dominio, sincroni o asincroni, implementano contratti dedicati e gestiscono la deserializzazione dell’evento, l’applicazione della logica associata e l’aggiornamento dello stato nell’event store.  
La rappresentazione degli eventi applicativi utilizza **CloudEvents**, che fornisce un formato standard e interoperabile.

Questo meccanismo supporta scenari di sincronizzazione e integrazione con componenti esterni e microservizi, mantenendo disaccoppiamento e consistenza applicativa.

## 1.4.8 REST e integrazioni interne
La comunicazione verso i microservizi legacy è gestita tramite un adapter REST basato su **RestTemplateService**.  
Mapper dedicati garantiscono la completa separazione tra:

- modelli legacy (Item, ItemDTO),  
- modelli del dominio moderno (ZoonEntity).

Questo approccio, combinato con il CQRS Light, consente a ZoonEngine di essere un core sostituibile senza modifiche all’interfaccia dei sistemi preesistenti.

## 1.4.9 Pipeline, Deployment e Operation
ZoonEngine è progettato per essere integrato in un ambiente cloud-native e gestito secondo pratiche DevOps e GitOps.

Le tecnologie utilizzate sono:

- **Docker**  
  per la containerizzazione del runtime Spring Boot e dei servizi complementari.

- **Kubernetes**  
  come orchestratore, responsabile della distribuzione dei pod, scalabilità automatica, rolling update e gestione del ciclo di vita applicativo.

- **GitLab CI/CD**  
  per pipeline di build, test, qualità, packaging e deploy automatico verso gli ambienti Kubernetes.

- **Argo** (ArgoCD e/o Argo Rollouts)  
  per l’approccio GitOps, la gestione dichiarativa delle configurazioni, il controllo dello stato dei deployment e il supporto a strategie progressive.

Questo stack operativo garantisce delivery continuo, rollback sicuri, osservabilità e coerenza tra repository e stato reale del cluster.

## 1.4.10 Librerie di supporto
Completano lo stack applicativo:

- Jackson per la serializzazione JSON,  
- Lombok per la riduzione del boilerplate,  
- Strumenti di logging integrati,  
- Utility di sicurezza e mapping.  

Tutti questi componenti sono confinati nello strato infrastrutturale, mantenendo il dominio indipendente da ogni dettaglio tecnologico.

