# Panoramica e architettura

[Indice](README.md) · [Componenti](componenti.md) · [Sviluppo](sviluppo-test.md)

## Finalità del framework

Sinergia è una piattaforma low-code per costruire applicazioni basate su
entità configurabili, processi BPMN, policy, permessi e regole Java.
L'amministratore definisce il modello in Admin UI; l'engine lo interpreta
a runtime per produrre strutture, dati e capacità visibili nel Client UI.
Una modifica di configurazione non richiede necessariamente un rilascio
software, ma richiede controllo dei riferimenti, pubblicazione e collaudo.

L'evoluzione del motore ha introdotto MongoDB per il dominio dinamico,
GridFS per i binari, jBPM/KIE per i processi e Keycloak per l'identità.
Questo non significa che tutti i dati siano in MongoDB: microservizi,
applicazioni, notifiche e log mantengono persistenza relazionale.
La continuità delle integrazioni è affidata a DTO e adapter espliciti,
non a una promessa di compatibilità universale fra qualsiasi distribuzione.

## Diagramma complessivo

![Architettura Sinergia: frontend, servizi e sistemi esterni](assets/architettura-sinergia.svg)

Il diagramma è ricreato, non un'immagine di un ambiente attualmente in
esecuzione. Le frecce rappresentano relazioni logiche, non ogni singola
chiamata REST. Dettaglio dei percorsi in [Componenti](componenti.md).

## Principi

### Architettura esagonale

Il dominio esprime significato e regole di business; gli input port
esprimono casi d'uso; gli output port espongono le dipendenze richieste.
Gli adapter traducono tali contratti verso MongoDB, Keycloak, KIE,
GridFS, Janino e microservizi REST. Il punto di composizione Spring
costruisce i servizi e collega le implementazioni.

```text
REST DTO → mapper → input port → servizio di dominio → output port
                                                       ↓
                                                    adapter
                                                       ↓
                                        MongoDB / KIE / IDM / REST
```

È un criterio di separazione, non l'affermazione che ogni classe sia
tecnologicamente pura: nel codice attuale esistono ObjectId, Lombok e
riferimenti a rappresentazioni infrastrutturali anche nei modelli o servizi.
Le estensioni devono ridurre queste dipendenze, non prenderle a modello.

### CQRS light

Si distinguono modello di configurazione (`SinergiaEntity`), istanza
persistita (`ItemDocument`) e proiezione di lettura (`ItemDTO`).
Il DTO viene arricchito e filtrato rispetto a profilo, policy e Job.
Non è event sourcing; non implica database separati per comandi e query
né ricostruzione automatica dei dati dal solo event store.

```mermaid
flowchart LR
 E[SinergiaEntity e componenti] --> P[Policy e ACE]
 P --> J[Job: permessi e azioni]
 E --> I[ItemDocument nel tenant]
 I --> D[ItemDTO per il profilo]
 J --> D
 D --> UI[Client UI]
 UI --> A[Azione autorizzata]
 A --> R[Built-in oppure regola Java]
 R --> DB[Persistenza]
 R --> K[KIE se richiesto]
```

Le definizioni versionate non sono copie dei dati di business e una
proiezione filtrata non deve sostituire integralmente il documento originale.
Per questo `saveItem` esegue merge dei soli campi editabili.

### Integrazione a eventi

Il dominio produce eventi, un port li pubblica, l'infrastruttura usa
Spring Application Events e una rappresentazione CloudEvents.
Listener e event store consentono propagazione e tracciamento.
Affidabilità, ordinamento, retry e idempotenza vanno verificati:
la pubblicazione di un evento non dimostra consegna esattamente una volta.

### Mapper come confine

DTO ↔ dominio, dominio ↔ documento e dominio ↔ sistema esterno
sono trasformazioni distinte. Etichette, ID e audit devono sopravvivere
a ogni passaggio; ObjectId ai confini HTTP/eventi deve essere una stringa
hex completa. Non esporre documenti Mongo direttamente come DTO.

## Stack e responsabilità

| Tecnologia | Impiego | Precauzione |
| --- | --- | --- |
| Java, Spring Boot | IoC, REST, sicurezza, eventi e gestione infrastrutturale | Versione JDK dipendente dal modulo |
| Angular | Admin UI e Client UI | Build e configurazione ambiente separate |
| MongoDB, Spring Data | Modelli, relazioni, identità engine e istanze per tenant | Replica set per transazioni |
| GridFS | Binari, metadati, versioni, thumbnail | Non equivale a versionare l'Item |
| PostgreSQL | Configurazione SQL, user manager, notifiche e log | Installer espliciti su database nuovi |
| Janino | Compilazione ed esecuzione di sorgenti Java configurati | Codice privilegiato, non sandbox |
| Mongock | ChangeUnit per dati tecnici di configurazione | Non sostituisce bootstrap e provisioning |
| Keycloak | OIDC/JWT e amministrazione identità in modalità dedicata | Separare client applicativo e amministrativo |
| Business Central | Progettazione, build e distribuzione BPMN/KJAR | Non è il runtime dei processi |
| KIE Server / jBPM | Istanze, task e avanzamento dei processi | Controllare esito semantico oltre a HTTP |
| Jackson, Lombok, SLF4J | JSON, generazione boilerplate e logging | Non registrare segreti |
| GitLab CI, registry, Kubernetes, Helm, ArgoCD | Modello operativo di build e rilascio | Disponibilità e versioni da confermare |

Docker e Testcontainers sono strumenti per ambienti esterni compatibili,
non prerequisiti applicabili al workspace Replit. L'uso di Argo Rollouts,
autoscaling o delivery progressivo è un'opzione infrastrutturale, non una
funzionalità accertata nella distribuzione esaminata.