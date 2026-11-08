# Installazione e gestione degli ambienti

[Indice](README.md) · [Persistenza](persistenza.md) · [GitOps](gitops.md)

## Regole per una nuova installazione

Questo capitolo è una procedura da eseguire solo con autorizzazione
operativa. Nessuno dei comandi è stato eseguito durante la riscrittura.
Non usare snapshot o database già popolati come bootstrap implicito.
Non avviare workflow backend senza runtime esplicito per database nuovi.

Separare:

- predisposizione risorse e segreti;
- schema PostgreSQL e collection MongoDB nuovi;
- seed tecnici Mongock;
- configurazione tenant/identità/KIE;
- pubblicazione applicazioni/modelli;
- collaudo positivo e negativo.

### PostgreSQL

Installer autorevole `sinergia-infra/db/postgres/install.sql`, include
schema degli specifici moduli e funziona con psql, non SQL generico.
Richiede database nuovo vuoto e conferma del **nome esatto**:

```bash
psql -v ON_ERROR_STOP=1 \
  -v CONFIRM_NEW_DATABASE="$PGDATABASE" \
  -f sinergia-infra/db/postgres/install.sql
```

Connessione da configurazione sicura. L'installer rifiuta database
riservati/non approvati, oggetti preesistenti e ruoli applicativi
con privilegi eccessivi. Non effettua drop o conversioni.
L'eventuale `WITH_LOCAL_ADMIN` è opzione esplicita per collaudo:
non pubblicare password né usarlo come account produttivo.

Schemi: `sinergia_user_manager`, `sinergia_entity`,
`sinergia_configurator`; ulteriori dati/log seguono i rispettivi SQL.
DDL automatico all'avvio non sostituisce questi installer.
Widget di base si preparano per organizzazione, non richiedono che
esistano già entità pubblicate. `user_login` è nello user manager.
Gli upgrade recenti per notifiche/cataloghi sono espliciti,
non automaticamente applicati all'avvio.

### MongoDB

Replica set nuovo e PRIMARY prima dell'initializer.
Seguire [Prima installazione MongoDB](persistenza.md#prima-installazione-mongodb).
Definizioni nuove sono DRAFT, nascoste; dati identità richiedono
relazioni coerenti. Seed tecnici e tracking Mongock non si copiano.
Configurare KIE per il tenant reale, non `SinergiaEngine`.

### Runtime esplicito

Lo script `sinergia-infra/scripts/require-new-runtime.sh`
richiede `SINERGIA_RUNTIME_CONFIG` esistente e marker
`SINERGIA_FRESH_INSTALLATION=1`. Richiede PGHOST, PGPORT, PGDATABASE,
PGUSER, POSTGRES_URI, SPRING_DATA_MONGODB_URI e valore
SINERGIA_ENGINE_API_URL terminante in `/ws-impl`.
Carica configurazione ed esporta MONGODB_URI coerente.
Non stampare il file e non committarlo.

Ordine consigliato da adattare: database/IDM/KIE → libreria condivisa →
servizi di log/configurazione/utenti → engine e sincronizzazione →
Core/Client/API → UI. Verificare readiness e non soltanto processo Java.
Le UI possono essere avviate indipendentemente, ma login, cataloghi
e dati richiedono backend raggiungibili.

## Ambiente locale esterno

Docker Compose è una modalità descritta per workstation con Docker
Engine/Desktop, **non per Replit**. Prerequisiti: compose verificato,
immagini accessibili, porte libere, volumi/credenziali dedicati.

| Componente | Mapping locale descritto |
| --- | --- |
| MongoDB | 27017 |
| Keycloak | 8000 → 8080 container |
| Business Central `kie-wb` | 8081 → 8080 |
| KIE Server | 8180 → 8080 |
| Mongo Express opzionale | 8082 → 8081 |

8082 può confliggere con User Manager; non copiare entrambi i mapping.
Rete bridge `mongo_net`, volume `mongodata:/data/db`, Mongo
`--bind_ip_all`, healthcheck `mongosh ping` descrivono il compose
originario, **non una configurazione sicura universale**.
Verificare bind/firewall, utenti e accesso esterno.

```bash
# Dalla directory del compose effettivamente verificato
docker compose up
docker compose down
```

Esempi non eseguiti; down non equivale a eliminare volumi.
Non usare `down -v` su dati da conservare.
Avvio manuale Docker Desktop/CLI permette di scegliere immagini,
variabili, ordine o sottoinsieme. Anche così le dipendenze delle
funzioni richieste devono essere presenti.

Standalone Mongo può sostenere prove CRUD limitate, ma replica
set non è “opzionale” per percorsi che usano transazioni:
`--replSet NOME_REPLICA_SET`, initiate e attesa PRIMARY.
Usare directConnection solo dove appropriato al setup locale,
non per rendere un cluster multi-nodo un singolo server.

## Workspace Replit

Gli script esistenti gestiscono processi nativi, non container.
Il modulo PostgreSQL espone binari: avvio, socket e persistenza
devono essere curati dall'infrastruttura. Non assumere un demone
automaticamente disponibile. Helpers di backup possono leggere
configurazioni stantie: il runtime esplicito è fonte dell'ambiente.

Engine usa JDK24; KIE/WildFly può richiedere un JDK distinto e
configurazione `standalone-full.xml` per i servizi. Su Replit KIE salva
istanze, task e timer in PostgreSQL (`sinergia_jbpm`), installato una
sola volta: vedi [Persistenza delle istanze KIE](persistenza-kie.md). Lo script
add-user di vecchie distribuzioni può essere incompatibile col JDK
nuovo: provisioning utenti va verificato separatamente, non
risolto pubblicando password o hash reali nel wiki.

Molti servizi JVM possono raggiungere il limite processi/thread
del container: `unable to create native thread` non prova sola
carenza heap. Prima del debug verificare processi orfani,
porta occupata e PID associato al workflow, evitando istanze duplicate.
Restart può tornare prima che Maven abbia compilato e Java aperto
la porta; attendere readiness e fine sincronizzazione.
La preview Client e l'accesso separato Admin sono UI distinte,
non motivo per avviare o ripristinare database.

## Kubernetes Develop

Modello operativo: ambiente condiviso con servizi reali per
integrazione end-to-end/manuale; test automatici in pipeline GitLab,
eventualmente Docker-in-Docker su runner esterni, non sul cluster
Develop come esecutore diretto.

Le descrizioni disponibili contraddicono “fully running” con
control plane/node pool sospesi. Non si dichiara attuale nessuno
dei due stati. Verificare accesso autorizzato, deployment, readiness
e applicazioni prima di usarlo.

Ingress per engine, API, Client, Client UI, Admin UI, jBPM,
Keycloak e Mailpit dipendono dagli host assegnati.
Le UI possono avere host diversi per tenant t1/t2; non dedurre
il tenant da una convenzione DNS senza configurazione.
Microservizi interni e ArgoCD possono essere ClusterIP:

```bash
# Esempio: namespace e service da verificare, porta locale scelta libera
kubectl --context "$KUBE_CONTEXT" -n "$NAMESPACE" \
  port-forward service/"$SERVICE" "$LOCAL_PORT:$SERVICE_PORT"
```

Nessun IP/domain societario viene presentato come endpoint corrente.
Rete VPN/VNet è requisito infrastrutturale se repository e registry
non sono pubblici.

## AKS: topologia descritta, da confermare

Valori riportati come dati tecnici della descrizione, non
raccomandazioni attuali o risorse live:

| Area | Descrizione |
| --- | --- |
| Cluster | Kubernetes 1.31.9, regione swedencentral |
| Accesso | RBAC Kubernetes, integrazione Microsoft Entra ID gestita, Azure RBAC K8s non attivo |
| OIDC | Issuer abilitato; workload identity non dimostrata solo dal flag |
| Identità | Cluster SystemAssigned, kubelet UserAssigned |
| System pool | Standard_D2ds_v5, 2 CPU/8 GB; 128 GB Managed, Ubuntu, zone 1/2/3, autoscale 2–3 |
| User pool | Standard_D4ads_v5, 4 CPU/16 GB; 150 GB Ephemeral, zone 1/2/3, autoscale 2–3 |
| Count | Snapshot sospeso: system 2/user 0; altra fonte system 3/user 2 |
| Diagnostica | Diagnostic settings dichiarati assenti in uno snapshot; monitoring namespace presente non prova raccolta control-plane |

Rete descritta: VNet 10.224.0.0/12; aks-subnet 10.224.0.0/16,
GatewaySubnet 10.225.0.0/24, aks-appgateway 10.238.0.0/24,
aks-virtualkubelet 10.239.0.0/16. Application Gateway e ACI non
risultavano dimostrati dalla sola presenza delle subnet.
VNet/NSG nel node resource group gestito: evitare modifiche manuali
non coordinate. Nomi di risorse e IP reali sono sostituiti da
parametri dell'ambiente, non da domini inventati.

NSG default: AllowVnet/AllowAzureLoadBalancer inbound poi deny;
AllowVnet/AllowInternet outbound poi deny. Regole custom
descritte: ingress Internet→IP load balancer su 80/443,
traffico bidirezionale con subnet on-prem 192.168.200.0/24.
Regole ampie non sono un modello di sicurezza da copiare in produzione.

VPN S2S descritta: VpnGw1 RouteBased, GatewaySubnet, ASN BGP 65515,
IPsec/IKEv1, IKE/ESP AES256 e integrità SHA256, DH Group 2,
SA lifetime 27000 secondi. Stato Succeeded era un dato dello snapshot,
non verifica attuale. Confermare policy con il responsabile rete,
non assumere che IKEv1/DH2 siano adeguati ai requisiti odierni.
Ingress, egress SLB e endpoint VPN sono IP differenti.

## Namespace e servizi

Sistema: kube-system, kube-public, kube-node-lease;
rete: calico-system, tigera-operator.
Piattaforma: argocd, ingress-nginx, cert-manager, monitoring,
keycloak, postgres-operator, mongodb-operator, mailpit.
Applicativo canonico: `sinergia`, eventuali `sinergia-t1`,
`sinergia-t2`. Namespace Mongo operator deve coincidere con
il manifest effettivo, non con un nome dedotto.

| Componente | Servizi/porte descritte |
| --- | --- |
| ArgoCD | application-controller-metrics 8082, notifications-controller-metrics 9001, redis 6379, redis-metrics 9121, repo-server 8081, repo-server-metrics 8084, server 80/443, server-metrics 8083; ClusterIP, redis-metrics headless nella descrizione |
| NGINX | controller LoadBalancer 80/443, admission ClusterIP 443, metriche 10254; ingressClass nginx, due repliche descritte |
| cert-manager | manager, cainjector, webhook; emissione/rinnovo, CA interna/ACME esterna |
| Keycloak | server 443, headless 8443, metriche 9000; PostgreSQL CNPG e PgBouncer 5432 |
| PostgreSQL | CNPG operator, servizi `r`, `ro`, `rw`, pooling PgBouncer; cluster applicativo e cluster servizi distinti |
| MongoDB | operator, tre pod `mongodb-0/1/2`, `mongodb-svc` 27017 |
| jBPM | StatefulSet `jbpm-0`, ClusterIP 8080/8001, headless 8080 |
| Mailpit | SMTP e inbox di test; non posta produttiva |
| Microservizi/UI | `communicator-service`, `log-manager-service`, `sinergia-<modulo>-service` porta 80; include eventuale servizio prova CI |

CNPG servizi r/ro/rw non sono tre database da modificare liberamente.
Namespace tenant descritti hanno jBPM e PostgreSQL dedicati; non
affermare che tutte le UI e tutti i servizi siano replicati.
Argo Application canonica `sinergia` governa risorse nell'ambito
configurato. Synced/Healthy è stato da controllare: non prova
login, autorizzazione e buon esito dei processi.

## Bootstrap Helm e risorse

Procedura **da confermare**, non applicata. Prerequisiti: cluster AKS
già creato, kubeconfig dedicato, kubectl/helm, registry OCI autorizzato,
rete verso GitLab/registry, values revisionati e segreti nuovi.
Lo script `aks_deployment.sh` è un riferimento operativo della
topologia descritta: non si presume presente nel workspace né
eseguibile senza revisione.

```bash
export KUBECONFIG="$KUBECONFIG_FILE"
kubectl cluster-info
# OCI_CHART e CHART_VERSION provengono dal catalogo autorizzato
helm upgrade "$RELEASE" -n "$NAMESPACE" --create-namespace --install \
  "$OCI_CHART" --version "$CHART_VERSION" -f "$VALUES_FILE"
```

Questo è un esempio parametrico non collaudato, non un chart inventato.
Versioni riportate nei materiali infrastrutturali:

| Ordine | Componente | Versione chart descritta |
| --- | --- | --- |
| 1 | Prometheus CRDs | 50.3.1 |
| 2 | cert-manager | 1.14.2 |
| 3 | ingress-nginx | 4.7.3 |
| 4 | ArgoCD | 5.34.6 |
| 5 | CloudNativePG operator | 0.19.0 |
| 6 | MongoDB operator | 0.13.0 |
| 7 | Mailpit | 0.17.1 |
| 8 | Keycloak | 16.1.7 |
| 9 | MongoDB cluster | 0.4.4 |

Sono versioni di chart, non necessariamente di prodotto; pacchetti
custom del fornitore non hanno un catalogo confermato qui.
Verificare compatibilità, disponibilità OCI e patch prima del deploy.
cert-manager richiede email ACME autorizzata, non un indirizzo inventato.

Dopo operator: namespace e PostgreSQL Keycloak, chart/values Keycloak;
namespace Sinergia, chart Mongo, risorse PostgreSQL applicative e
servizi; StatefulSet jBPM. I deploy separati KIE Server/workbench
risultavano commentati nello script descritto: non considerarli attivi.
Ingress values, keycloak values, mongodb values, namespace YAML,
cluster SQL YAML e Application Argo sono file distinti da revisionare.

## Replica cert/prod

Replica coordinata, non copia indiscriminata di segreti/dati:

1. Cluster/versione/pool, identità System/UserAssigned e rete VNet/subnet/
   NSG/VPN; capacità e storage dedicati.
2. Kubeconfig nuovo e selezione contesto verificata.
3. Repository GitOps dedicato e configurazioni Helm/Argo aggiornate.
4. Host ingress, TLS/ACME, namespace e tag immagini reali.
5. Credenziali DB, JWT, KIE, Keycloak e token **nuovi**.
6. Nuovi database vuoti e installer espliciti; niente restore implicito.
7. Regole pipeline per cert/prod e repository destinazione.
8. Application Argo corretta, sync e verifica readiness.
9. Collaudo identità/accessi/processi e piano di rollback applicativo.

Mailpit solo non-produzione; SMTP reale configurato separatamente.
Template CI può essere riusato, ma routing ambiente/rules richiedono
estensione: non basta cambiare il nome del repository.
Una sync non dichiara operativo l'ambiente senza verifiche.