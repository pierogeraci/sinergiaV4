# Documentazione Architettura Azure – Ambiente AKS `hnzoon-dev`

## 6.1. Panoramica Generale

L’ambiente di sviluppo del prodotto aziendale si basa su un’infrastruttura Kubernetes erogata tramite Azure Kubernetes Service (AKS). L’intera soluzione è stata predisposta da un fornitore terzo, che ha configurato un cluster in una regione Azure dedicata, integrandolo con i sistemi interni attraverso un collegamento VPN site-to-site. Questo ambiente rappresenta il riferimento principale per le attività di sviluppo e testing del prodotto, poiché ospita microservizi, frontend e componenti infrastrutturali che ne costituiscono l’ecosistema operativo.

Il cluster è inoltre connesso al sistema GitLab aziendale, collocato on-prem, che funge da repository per codice, pipeline CI/CD e configurazioni GitOps. Tale integrazione consente un flusso di rilascio automatizzato, supervisionato da strumenti come ArgoCD, pur non ancora analizzati in questa fase.

---

## 6.2. Dettagli Cluster AKS

### 6.2.1 Informazioni Generali

Il cluster AKS `hnzoon-dev` è configurato secondo un modello moderno di piattaforma, basato su Kubernetes versione `1.31.9`. La scelta della regione `swedencentral` suggerisce considerazioni legate a disponibilità, performance o requisiti contrattuali con il fornitore. RBAC è attivo con gestione interna Kubernetes, mentre l’autenticazione utente è delegata mediante Azure Active Directory, pur non sfruttando il modello esteso Azure RBAC per Kubernetes.

L’abilitazione dell’OIDC Issuer indica un orientamento verso l’integrazione con meccanismi di workload identity, contribuendo a una gestione delle identità più sicura e moderna.

| Parametro | Valore |
|----------|--------|
| Nome cluster | hnzoon-dev |
| Resource Group | hnzoon-dev_group |
| Regione | swedencentral |
| Kubernetes Version | 1.31.9 |
| RBAC | Abilitato (enableRbac: true) |
| Azure AD Integration | Abilitata (aadProfile.managed: true) |
| Azure RBAC for K8s | Disabilitato |
| Stato del Control Plane | Stopped |
| OIDC Issuer | Abilitato |

Il cluster resta completamente operativo lato piattaforma solo dopo l’avvio tramite comando Azure CLI, essendo in modalità sospesa.

---

## 6.3. Identità e Sicurezza

### 6.3.1 Identità

La gestione delle identità in AKS avviene attraverso un mix di identità di sistema e identità assegnate all'infrastruttura di esecuzione. Il cluster utilizza una Managed Identity di tipo **SystemAssigned**, utile per semplificare le operazioni che richiedono interazioni con risorse Azure, senza la necessità di mantenere credenziali statiche.

Parallelamente, i nodi (tramite kubelet) utilizzano una **UserAssigned Managed Identity**, spesso necessaria per accedere ad altri servizi Azure (Registry, Key Vault, ecc.) seguendo best practice che separano privilegi e responsabilità tra control plane e worker nodes.

| Componente | Tipo | Note |
|-----------|------|-------|
| Cluster Identity | SystemAssigned | Identità gestita di cluster |
| Kubelet Identity | UserAssigned | Nome risorsa: hnzoon-dev-agentpool |

Questa configurazione afferma una struttura identitaria coerente con scenari aziende di media-alta maturità, già predisposta ad evoluzioni verso Workload Identity.

---

## 6.4. Rete e Connettività

### 6.4.1 Virtual Network

Il cluster risiede all'interno di una Virtual Network dedicata, che fornisce isolamento, controllo del traffico e integrazione con la rete on-prem. La dimensione dello spazio di indirizzi (`10.224.0.0/12`) è piuttosto ampia, e suggerisce la volontà del fornitore di predisporre margini di crescita significativi per futuri ambienti, componenti o servizi.

| Parametro | Valore |
|----------|--------|
| Nome VNet | aks-vnet-23639837 |
| Resource Group | MC_hnzoon-dev_group_hnzoon-dev_swedencentral |
| Address Space | 10.224.0.0/12 |

La gestione è interamente contenuta nel *node resource group*, creato automaticamente da Azure e non destinato a modifiche manuali, elemento tipico degli ambienti AKS gestiti.

### 6.4.2 Subnet

La VNet è suddivisa in più subnet, ciascuna con un ruolo specifico. Questa segmentazione rivela un design che, seppur non complesso, è orientato alla separazione logica delle funzioni di rete: nodi Kubernetes, gateway VPN, potenziale Application Gateway e servizi ACI (virtual kubelet).

| Nome Subnet | CIDR | Utilizzo | Note |
|-------------|-------|----------|------|
| aks-subnet | 10.224.0.0/16 | Worker Nodes (agentpool, userpool) | Associato NSG |
| GatewaySubnet | 10.225.0.0/24 | VPN Gateway Azure | Necessaria per S2S |
| aks-appgateway | 10.238.0.0/24 | Subnet per Application Gateway | Nessun gateway presente |
| aks-virtualkubelet | 10.239.0.0/16 | Virtual Kubelet / ACI | Spazio insolitamente ampio |

La presenza della subnet per Virtual Kubelet suggerisce che il fornitore intendeva (o ha predisposto) una possibile integrazione con Azure Container Instances, anche se in questa fase non è presente evidenza di suo utilizzo effettivo.

---

## 6.4.3 Network Security Group (NSG)

Il controllo del traffico di rete è affidato al Network Security Group `aks-agentpool-23639837-nsg`, associato alla subnet dei nodi. Oltre alle regole predefinite, sono presenti alcune regole personalizzate che riflettono la reale operatività del cluster: accesso da Internet verso l’ingress controller e piena connettività bidirezionale tra AKS e rete on-prem tramite VPN.

### Regole Default Inbound

- AllowVnetInBound  
- AllowAzureLoadBalancerInBound  
- DenyAllInBound  

### Regole Default Outbound

- AllowVnetOutBound  
- AllowInternetOutBound  
- DenyAllOutBound  

### Regole Custom

| Nome | Direzione | Origine | Destinazione | Porte | Azione | Note |
|------|-----------|---------|--------------|-------|--------|------|
| k8s-azure-lb_allow_IPv4_* | Inbound | Internet | 9.223.203.58 | 80,443 | Allow | Accesso pubblico verso ingress |
| AllowAnyCustomAnyOutbound | Outbound | * | 192.168.200.0/24 | * | Allow | Accesso a GitLab on-prem |
| AllowCidrBlockCustomAnyInbound | Inbound | 192.168.200.0/24 | * | * | Allow | Accesso da on-prem al cluster |

Questo schema di sicurezza riflette un ambiente orientato allo sviluppo, dove è accettabile una maggiore permissività (full inbound/outbound da rete on-prem) a vantaggio della facilità operativa.

---

## 6.5. Endpoint Pubblici e Ingress

L’esposizione dei servizi verso l’esterno è realizzata tramite due componenti fondamentali:

1. un IP pubblico usato come egress del cluster,  
2. un IP associato al Load Balancer che fronteggia l’ingress controller NGINX.

La presenza del DNS `zoon-dev-ingress.swedencentral.cloudapp.azure.com` indica che il cluster è già predisposto a ospitare applicazioni raggiungibili via HTTPS, con eventuale terminazione TLS affidata all’ingress stesso.

### 6.5.1 IP Pubblici Principali

| Tipo | IP | Note |
|------|----|------|
| Ingress pubblico | 9.223.203.58 | NGINX ingress controller |
| DNS ingress | zoon-dev-ingress.swedencentral.cloudapp.azure.com | FQDN applicazioni |
| Egress IP cluster | 9.223.187.219 | Outbound traffic (SLB) |
| VPN Gateway IP | 20.91.134.224 | Endpoint Azure VPN |

### 6.5.2 Ingress Controller

Il controller NGINX è la componente che gestisce routing, regole, certificati ed esposizione dei microservizi. La sua configurazione è gestita tramite Kubernetes e, tipicamente, tramite ArgoCD (non ancora analizzato in questa fase).

Questo valore rilevato nei tag degli IP conferma la corretta associazione al servizio di tipo LoadBalancer.

---

## 6.6. Connettività On-Prem tramite VPN

La connettività è realizzata tramite una VPN site-to-site, indispensabile per integrare AKS con GitLab aziendale e altri sistemi interni. La soluzione utilizza un gateway Azure configurato in modalità RouteBased, supportato da una subnet dedicata.

### 6.6.1 Azure Virtual Network Gateway

| Campo | Valore |
|-------|--------|
| Nome | humanativa_VPN |
| Tipo | VpnGw1 (RouteBased) |
| Public IP | 20.91.134.224 |
| ASN BGP | 65515 |
| Subnet | GatewaySubnet |

La configurazione, benché semplice, è coerente e adeguata allo scenario.

### 6.6.2 Local Network Gateway (On-Prem)

| Campo | Valore |
|------|---------|
| Nome | humanativa_VPN_local_gateway |
| IP On-Prem | 2.40.108.162 |
| Address space | 192.168.200.0/24 |

Questa rete rappresenta la porzione on-prem realmente raggiungibile da AKS.

### 6.6.3 Connessione VPN

| Parametro | Valore |
|-----------|--------|
| Nome | humanativa_GitLab |
| Tipo | IPsec |
| Protocollo | IKEv1 |
| Stato | Succeeded |

#### Policy IPsec

- AES256 (IKE)
- SHA256 (integrity)
- AES256 (ESP)
- SHA256 (ESP integrity)
- DH Group 2
- SA Lifetime: 27000s

### 6.6.4 Riassunto Connettività

La VPN stabilisce un collegamento stabile e bidirezionale tra:

- cluster AKS  
- rete aziendale interna (`192.168.200.0/24`)  

Garantendo che GitLab e altri servizi essenziali possano comunicare con il cluster e viceversa.  
È una configurazione tipica di ambienti GitOps ibridi.

---

## 6.7. Node Pools

Il cluster definisce due gruppi di nodi separati: un node pool di sistema (System) e un node pool applicativo (User). La presenza di autoscaling permette flessibilità, sebbene allo stato attuale entrambi siano fermi poiché il cluster è stoppato.

### 6.7.1 System Node Pool (`agentpool`)

| Parametro | Valore |
|-----------|--------|
| VM Size | Standard_D2ds_v5 |
| Count | 2 (autoscaling 2–3) |
| OS | Ubuntu |
| Disk | 128 GB Managed |
| Availability Zones | 1,2,3 |
| Stato | Stopped |

Questo pool ospita i componenti essenziali del cluster.

### 6.7.2 User Node Pool (`userpool`)

| Parametro | Valore |
|-----------|--------|
| VM Size | Standard_D4ads_v5 |
| Count | 0 (autoscaling 2–3) |
| Disk | 150 GB Ephemeral |
| Availability Zones | 1,2,3 |
| Stato | Stopped |

Il fatto che il node pool utente abbia `count: 0` indica che le applicazioni non sono attive in questa fase o che il fornitore ha scelto una configurazione orientata a minimizzare i costi tramite spin-up automatico.

---

## 6.8. Monitoring e Diagnostic Settings

Dall’analisi risulta che non è stata configurata alcuna diagnostica per il cluster. Questo significa che eventi, audit, log del control plane e metriche non vengono inviati a un sistema centralizzato.

## 6.9. Struttura logica del cluster e componenti installati

L’ambiente Kubernetes `hnzoon-dev` è organizzato secondo una chiara separazione tra:

- namespace **di sistema** (componenti core Kubernetes e rete),
- namespace **di piattaforma** (componenti infrastrutturali condivisi),
- namespace **applicativi** legati al dominio di business Zoon.

Questa strutturazione consente di isolare responsabilità, semplificare i permessi e rendere più leggibile la mappatura tra servizi tecnici e funzionali.

### 6.9.1 Namespace presenti

Di seguito l’elenco dei namespace rilevati nel cluster:

| Namespace         | Ruolo principale                         | Note sintetiche                                                    |
|-------------------|-------------------------------------------|--------------------------------------------------------------------|
| kube-system       | Sistema                                  | Componenti core AKS/Kubernetes                                    |
| kube-public       | Sistema                                  | Risorse accessibili pubblicamente (documentazione, config)        |
| kube-node-lease   | Sistema                                  | Gestione lease nodi K8s                                           |
| calico-system     | Rete                                     | Calico (networking e network policy)                              |
| tigera-operator   | Rete                                     | Operatore Tigera/Calico                                           |
| argocd            | Piattaforma                              | GitOps, gestione deployment applicativi                           |
| ingress-nginx     | Piattaforma                              | Ingress controller HTTP/HTTPS                                     |
| cert-manager      | Piattaforma                              | Gestione certificati TLS                                          |
| monitoring        | Piattaforma                              | Stack di monitoraggio (da dettagliare)                            |
| keycloak          | Piattaforma                              | Identity & Access Management (SSO)                                |
| postgres-operator | Piattaforma                              | Operatore CloudNativePG (PostgreSQL)                              |
| mongodb-operator  | Piattaforma                              | Operatore MongoDB                                                 |
| mailpit           | Piattaforma                              | SMTP e interfaccia web per test email                             |
| zoon              | Applicativo                              | Ambiente principale Zoon (core, servizi e frontend)               |
| zoon-t1           | Applicativo                              | Ambiente/tenant Zoon T1 (istanza di test/tenant separato)         |
| zoon-t2           | Applicativo                              | Ambiente/tenant Zoon T2 (istanza di test/tenant separato)         |

Questa suddivisione permette di distinguere chiaramente:

- ciò che è **gestione della piattaforma** (rete, identity, ingress, GitOps),
- da ciò che è **dominio applicativo** (microservizi, database e frontend Zoon).

---

## 6.10. Componenti di piattaforma

In questa sezione sono descritti i principali componenti infrastrutturali installati nel cluster, che abilitano funzionalità trasversali a tutte le applicazioni.

### 10.1 ArgoCD (namespace argocd)

ArgoCD è utilizzato come motore GitOps per il deploy dei microservizi e delle componenti applicative del cluster.  
L’installazione presente include tutti i componenti core necessari per la gestione del ciclo di vita applicativo:

- argocd-application-controller  
- argocd-repo-server  
- argocd-server  
- argocd-redis  
- argocd-notifications-controller  

Questi pod garantiscono la sincronizzazione continua tra repository Git e stato reale delle risorse Kubernetes.

#### Servizi esposti da ArgoCD

| Service                                 | Tipo       | Cluster IP     | Porte            |
|-----------------------------------------|------------|----------------|------------------|
| argocd-application-controller-metrics   | ClusterIP  | 10.0.102.68    | 8082/TCP         |
| argocd-notifications-controller-metrics | ClusterIP  | 10.0.148.55    | 9001/TCP         |
| argocd-redis                            | ClusterIP  | 10.0.82.64     | 6379/TCP         |
| argocd-redis-metrics                    | ClusterIP  | None           | 9121/TCP         |
| argocd-repo-server                      | ClusterIP  | 10.0.11.154    | 8081/TCP         |
| argocd-repo-server-metrics              | ClusterIP  | 10.0.128.77    | 8084/TCP         |
| argocd-server                           | ClusterIP  | 10.0.39.99     | 80/TCP, 443/TCP  |
| argocd-server-metrics                   | ClusterIP  | 10.0.89.204    | 8083/TCP         |

Tutti i servizi sono interni al cluster (ClusterIP), indicando una scelta precisa di non esporre ArgoCD pubblicamente.

#### Application ArgoCD configurata nel cluster

| Application | Sync Status | Health Status |
|------------|-------------|---------------|
| zoon       | Synced      | Healthy       |

L’Application `zoon` è il punto di ingresso GitOps dell’intero dominio applicativo.  
Lo stato *Synced/Healthy* conferma che il cluster riflette esattamente la configurazione definita nei repository Git.



---

### 6.10.2 Ingress Controller (namespace ingress-nginx)

L’esposizione HTTP/HTTPS verso l’esterno è affidata a un Ingress Controller basato su NGINX.  
Due repliche del controller garantiscono disponibilità elevata e resilienza.

Il servizio principale è un LoadBalancer pubblico che rappresenta il singolo punto di ingresso verso il cluster.

#### Servizi nel namespace ingress-nginx

| Service                       | Tipo         | Cluster IP   | External IP   | Porte                    |
|-------------------------------|--------------|--------------|----------------|---------------------------|
| ingress-nginx-controller      | LoadBalancer | 10.0.58.195  | 9.223.203.58   | 80/TCP, 443/TCP           |
| ingress-nginx-controller-adm. | ClusterIP    | 10.0.148.233 | None           | 443/TCP                   |
| ingress-nginx-controller-metr | ClusterIP    | 10.0.84.88   | None           | 10254/TCP                 |

Punti chiave:

- IP pubblico: **9.223.203.58**  
- Porte aperte: **80** e **443**  
- IngressClass: **nginx**

Tutti gli ingress definiti nei vari namespace del cluster utilizzano questo controller come interfaccia verso l’esterno, inoltrando traffico verso i rispettivi backend applicativi.

---

### 6.10.3 Gestione certificati TLS (namespace cert-manager)

Nel namespace `cert-manager` risiede l’infrastruttura responsabile dell’emissione e gestione dei certificati TLS.

Componenti principali:

- cert-manager  
- cert-manager-cainjector  
- cert-manager-webhook  

Questi elementi permettono:

- la generazione automatica dei certificati TLS per gli ingress,  
- il rinnovo automatico dei certificati prossimi alla scadenza,  
- il supporto a CA interne o esterne (es. Let's Encrypt tramite ACME),  
- la validazione dei certificati tramite webhook.



---

### 6.10.4 Identity e autenticazione (namespace keycloak)

Keycloak è il componente centralizzato per la gestione delle identità utente e applicative.  
È utilizzato per:

- autenticazione,  
- autorizzazioni,  
- gestione ruoli,  
- Single Sign-On (SSO) per frontend e servizi Zoon.

Nel namespace sono presenti sia l’istanza applicativa Keycloak sia il suo database PostgreSQL, gestito tramite CloudNativePG.

#### Pod principali

| Pod                       | Ruolo                                      |
|---------------------------|---------------------------------------------|
| keycloak-0                | Server Keycloak (Identity Provider)         |
| pg-cluster-keycloak-1     | Nodo database PostgreSQL (CNPG)             |
| pg-bouncer-keycloak-*     | Connection pooling verso il database        |

#### Servizi esposti nel namespace keycloak

| Service                 | Tipo       | Cluster IP     | Porte     | Descrizione                                |
|------------------------|------------|----------------|-----------|--------------------------------------------|
| keycloak               | ClusterIP  | 10.0.30.213    | 443/TCP   | Endpoint HTTPS interno                     |
| keycloak-headless      | ClusterIP  | None           | 8443/TCP  | Accesso diretto ai pod                     |
| keycloak-metrics       | ClusterIP  | 10.0.139.246   | 9000/TCP  | Metriche per Prometheus                    |
| pg-bouncer-keycloak    | ClusterIP  | 10.0.10.78     | 5432/TCP  | Connection pool PostgreSQL                 |
| pg-cluster-keycloak-r  | ClusterIP  | 10.0.112.51    | 5432/TCP  | Replica in lettura                          |
| pg-cluster-keycloak-ro | ClusterIP  | 10.0.29.192    | 5432/TCP  | Replica read-only                           |
| pg-cluster-keycloak-rw | ClusterIP  | 10.0.149.166   | 5432/TCP  | Nodo primario read/write                   |

Keycloak è esposto esternamente tramite Ingress dedicato, che permette agli utenti e alle applicazioni di accedere al sistema tramite HTTPS.

## 10.5 Database e operatori

Nel cluster sono presenti due operatori principali per la gestione dei database.

### PostgreSQL (namespace postgres-operator)

Operator: CloudNativePG  
Pod presenti:
- cloudnative-pg-operator-…

Funzioni principali:
- provisioning dei cluster PostgreSQL
- gestione primaria/replica
- failover automatico
- esposizione dei service r, ro, rw
- supporto a PgBouncer


### MongoDB (namespace mongodb-operator)

Operator: MongoDB Kubernetes Operator  
Pod:
- mongodb-k8s-operator-…

Cluster MongoDB nel namespace zoon:
- mongodb-0
- mongodb-1
- mongodb-2

Service:
- mongodb-svc (ClusterIP, porta 27017)


## 10.6 Mailpit (namespace mailpit)

Mailpit fornisce un servizio SMTP e una webmail per intercettare le email generate dall’applicazione in ambiente di sviluppo.

Pod:
- mailpit-…

Service:
- mailpit (ClusterIP)


## 6.11. Componenti applicativi Zoon

Il dominio Zoon è suddiviso in tre namespace:
- zoon
- zoon-t1
- zoon-t2

Questa struttura permette di mantenere istanze distinte del dominio applicativo, ciascuna con propri componenti e database.


## 11.1 Namespace zoon

### Motore BPM

Pod:
- jbpm-0

Service:
- jbpm (ClusterIP, 8080/TCP, 8001/TCP)
- jbpm-headless (ClusterIP None, 8080/TCP)


### Database PostgreSQL

Service:
- pg-bouncer-zoon
- pg-bouncer-zoon-services
- pg-cluster-zoon-r
- pg-cluster-zoon-ro
- pg-cluster-zoon-rw
- pg-cluster-zoon-services-r
- pg-cluster-zoon-services-ro
- pg-cluster-zoon-services-rw


### Database MongoDB (cluster a 3 nodi)

Pod:
- mongodb-0
- mongodb-1
- mongodb-2

Service:
- mongodb-svc (ClusterIP, 27017/TCP)


### Microservizi applicativi Zoon

Service (porta 80/TCP):
- communicator-service
- log-manager-service
- zoon-admin-ui-service
- zoon-api-service
- zoon-client-service
- zoon-client-ui-service
- zoon-configurator-service
- zoon-core-service
- zoon-engine-service
- zoon-entity-service
- zoon-test-cicd-service
- zoon-user-manager-service


## 6.11.2 Namespace zoon-t1 e zoon-t2

I namespace zoon-t1 e zoon-t2 rappresentano istanze parallele del dominio Zoon.

Componenti presenti:

### Motore BPM
Service:
- jbpm (ClusterIP, 8080/TCP, 8001/TCP)
- jbpm-headless (ClusterIP None, 8080/TCP)

### PostgreSQL
Service:
- pg-bouncer-zoon
- pg-cluster-zoon-r
- pg-cluster-zoon-ro
- pg-cluster-zoon-rw

La struttura è identica per entrambi i namespace. Ogni nuovo tenant per un nuovo cliente prevede un namespace dedicato per l'istanza di jbpm


## 6.13. Ingress, DNS e punti di accesso esterni

Tutti gli ingress mappano verso l’IP pubblico del LoadBalancer dell’ingress controller (9.223.203.58) e utilizzano come ingressClass la classe nginx.

### Elenco completo degli ingress

| NAMESPACE | NAME                     | CLASS | HOSTS                                                                                               | ADDRESS        | PORTS     | AGE |
|-----------|--------------------------|-------|------------------------------------------------------------------------------------------------------|----------------|-----------|-----|
| keycloak  | keycloak                 | nginx | keycloak-dev.zoon.digital                                                                            | 9.223.203.58   | 80, 443   | 134d |
| zoon-t1   | jbpm-ingress             | nginx | t1-jbpm-dev.zoon.digital                                                                             | 9.223.203.58   | 80, 443   | 63d |
| zoon-t2   | jbpm-ingress             | nginx | t2-jbpm-dev.zoon.digital                                                                             | 9.223.203.58   | 80, 443   | 63d |
| zoon      | jbpm-ingress             | nginx | jbpm-dev.zoon.digital                                                                                | 9.223.203.58   | 80, 443   | 83d |
| zoon      | zoon-admin-ui-ingress    | nginx | zoon-adminui-dev.zoon.digital, t1-zoon-adminui-dev.zoon.digital, t2-zoon-adminui-dev.zoon.digital   | 9.223.203.58   | 80, 443   | 88d |
| zoon      | zoon-api-ingress         | nginx | zoon-api-dev.zoon.digital                                                                            | 9.223.203.58   | 80, 443   | 88d |
| zoon      | zoon-client-ingress      | nginx | zoon-client-dev.zoon.digital                                                                         | 9.223.203.58   | 80, 443   | 88d |
| zoon      | zoon-client-ui-ingress   | nginx | t1-zoon-clientui-dev.zoon.digital, t2-zoon-clientui-dev.zoon.digital                                | 9.223.203.58   | 80, 443   | 88d |
| zoon      | zoon-engine-ingress      | nginx | zoon-engine-dev.zoon.digital                                                                         | 9.223.203.58   | 80, 443   | 88d |

### Endpoint esterni principali

Keycloak:
- keycloak-dev.zoon.digital

Jbpm:
- jbpm-dev.zoon.digital (namespace zoon)
- t1-jbpm-dev.zoon.digital (namespace zoon-t1)
- t2-jbpm-dev.zoon.digital (namespace zoon-t2)

Frontend / API Zoon:
- zoon-adminui-dev.zoon.digital (+ varianti t1-…, t2-…)
- zoon-api-dev.zoon.digital
- zoon-client-dev.zoon.digital
- t1-zoon-clientui-dev.zoon.digital
- t2-zoon-clientui-dev.zoon.digital
- zoon-engine-dev.zoon.digital

Questa configurazione conferma:
- l’uso di un dominio dedicato *.zoon.digital per l’ambiente dev
- la separazione logica degli endpoint per istanza (t1, t2) pur condividendo lo stesso ingress controller
- la mappatura host → servizio backend nei vari namespace

## 6.14. Sintesi architetturale lato cluster

In sintesi, il cluster hnzoon-dev implementa:

### Piattaforma Kubernetes in Azure (AKS)
- rete Calico
- ingress NGINX
- certificati gestiti da cert-manager
- identity centralizzata con Keycloak
- database gestiti tramite operator (CloudNativePG, MongoDB operator)
- strumenti di supporto (Mailpit, monitoring)

### Dominio applicativo Zoon
- namespace principale: zoon
- namespace aggiuntivi: zoon-t1, zoon-t2
- componenti core, API, frontend e motore BPM
- database SQL e NoSQL dedicati a ciascun namespace
- esposizione tramite ingress con host dedicati nel dominio zoon.digital

### Architettura GitOps
- gestione centralizzata tramite ArgoCD
- Application "zoon" in stato Synced/Healthy
- deploy coerente e ripetibile dell’intero stack applicativo

Questa architettura costituisce una base modulare e scalabile, adatta alla futura creazione di ulteriori ambienti (ad esempio pre-produzione e produzione), riutilizzando lo stesso modello basato su namespace, operator, ingress e GitOps.


## 6.15. Architettura GitOps e flussi di deployment (ArgoCD)

Il cluster hnzoon-dev utilizza ArgoCD come motore GitOps per il deployment e l’allineamento continuo delle risorse Kubernetes. L’approccio GitOps permette di mantenere una relazione diretta tra configurazioni dichiarative versionate nei repository Git e lo stato effettivo delle risorse nel cluster.

### 15.1 Struttura delle Application ArgoCD

Nel namespace argocd è presente l’Application principale:

- zoon

Questa Application gestisce il deployment del dominio applicativo Zoon, includendo:
- microservizi
- motore BPM
- database gestiti tramite operator
- ingress
- configurazioni di namespace

La Application risulta nello stato:
- Sync Status: Synced
- Health Status: Healthy

### 6.15.2 Sincronizzazione delle configurazioni

ArgoCD confronta in modo continuo:
- lo stato dichiarativo presente nel repository Git
- lo stato reale del cluster Kubernetes

In caso di differenze:
- può segnalarle all’amministratore
- può applicare le modifiche automaticamente (sync automatica, se abilitata)
- può forzare la convergenza verso la configurazione definita in Git

### 6.15.3 Flusso di deployment GitOps

Il processo di deployment segue le fasi:

1. Commit delle modifiche nel repository Git contenente i manifest applicativi o Helm chart.
2. ArgoCD rileva automaticamente la variazione nel repository tracciato.
3. L’Application associata entra in stato OutOfSync.
4. ArgoCD esegue la sincronizzazione delle risorse.
5. Le nuove versioni vengono distribuite nel cluster hnzoon-dev.

### 6.15.4 Modello di gestione dei componenti Zoon

La Application zoon governa le configurazioni dei namespace:
- zoon
- zoon-t1
- zoon-t2

e dei relativi componenti:
- microservizi
- database PostgreSQL e MongoDB
- jbpm
- ingress e servizi esposti

### 6.15.5 Benefici operativi del modello GitOps

L’uso di ArgoCD nel cluster hnzoon-dev consente:
- tracciabilità completa delle modifiche tramite Git
- rollback immediati mediante revert dei commit
- deployment riproducibili
- separazione chiara tra sviluppo, provisioning e gestione operativa
- validazione automatica dello stato delle risorse

L’adozione di ArgoCD rappresenta quindi il componente centrale del modello di gestione e delivery dell’ambiente hnzoon-dev.

## 6.16. Procedura di bootstrap infrastrutturale (script [aks_deployment.sh](https://git.humanativaspa.lan/zoon-refactoring-infra/hnzoon-dev/-/blob/main/infra/zoon/aks_deployment.sh?ref_type=heads))

## 6.16 Procedura di bootstrap infrastrutturale (script `aks_deployment.sh`)

La predisposizione dell’infrastruttura di base del cluster `hnzoon-dev` viene eseguita tramite lo script:

```
infra/zoon/aks_deployment.sh
```

Lo script assume di lavorare contro un cluster AKS già esistente e utilizza un kubeconfig dedicato.

---

### 6.16.1 Prerequisiti

- Cluster AKS creato e raggiungibile.
- File kubeconfig locale (es. `hnzoon-dev.kubeconfig`).
- Accesso al registry Harbor `oci://harbor.ccoe.activadigital.it`.
- CLI installate:
  - `kubectl`
  - `helm`
- Connettività verso la rete on-prem (GitLab, registries, ecc.).

---

### 6.16.2 Selezione del kubeconfig

All’inizio dello script viene impostata la variabile di ambiente `KUBECONFIG`:

```bash
export KUBECONFIG="hnzoon-dev.kubeconfig"
kubectl cluster-info
```

Questo permette di indirizzare tutti i comandi `kubectl` e `helm` verso il cluster `hnzoon-dev`.

Per un nuovo ambiente (es. `hnzoon-cert`, `hnzoon-prod`) sarà sufficiente:

- predisporre un kubeconfig dedicato (es. `hnzoon-cert.kubeconfig`)
- aggiornare la variabile `KUBECONFIG` di conseguenza

---

### 6.16.3 Installazione componenti infrastrutturali via Helm

Lo script installa o aggiorna una serie di componenti fondamentali della piattaforma, utilizzando chart Helm ospitati su Harbor.

#### Prometheus CRDs (monitoring di base)

```bash
helm upgrade prometheus-crds -n monitoring --create-namespace --install \
  oci://harbor.ccoe.activadigital.it/navarcos/prometheus-crds-navarcos \
  --version 50.3.1
```

#### Cert-manager (gestione certificati TLS)

```bash
helm upgrade cert-manager -n cert-manager --create-namespace --install \
  oci://harbor.ccoe.activadigital.it/navarcos/cert-manager-navarcos \
  --version 1.14.2 \
  --set acmeRegistrationEmail="stefano.pirone@hndigee.it"
```

#### Ingress NGINX (controller HTTP/HTTPS)

```bash
helm upgrade ingress-nginx -n ingress-nginx --create-namespace --install \
  oci://harbor.ccoe.activadigital.it/navarcos/ingress-nginx-navarcos \
  --version 4.7.3 \
  -f ./aks_resources/ingress-nginx.values.yaml
```

#### ArgoCD (motore GitOps)

```bash
helm upgrade argocd -n argocd --create-namespace --install \
  oci://harbor.ccoe.activadigital.it/navarcos/argo-cd-navarcos \
  --version 5.34.6
```

#### CloudNativePG operator (PostgreSQL)

```bash
helm upgrade cloudnative-pg-operator -n postgres-operator --create-namespace --install \
  oci://harbor.ccoe.activadigital.it/navarcos/cloudnative-pg-navarcos \
  --version 0.19.0
```

#### MongoDB operator

```bash
helm upgrade mongodb-operator -n mongodb --create-namespace --install \
  oci://harbor.ccoe.activadigital.it/navarcos/mongodb-operator-navarcos \
  --version 0.13.0
```

#### Mailpit (SMTP e inbox di sviluppo)

```bash
helm upgrade mailpit -n mailpit --create-namespace --install \
  oci://harbor.ccoe.activadigital.it/navarcos/mailpit-navarcos \
  --version 0.17.1
```

---

### 6.16.4 Provisioning Keycloak (namespace e database)

Creazione namespace e cluster PostgreSQL per Keycloak:

```bash
kubectl apply -f ./aks_resources/keycloak-namespace.yaml
kubectl apply -f ./aks_resources/keycloak-postgresql.yaml
```

Installazione di Keycloak tramite Helm:

```bash
helm upgrade keycloak -n keycloak --create-namespace --install \
  oci://harbor.ccoe.activadigital.it/navarcos/keycloak-navarcos \
  --version 16.1.7 \
  -f ./aks_resources/keycloak.values.yaml
```

---

### 6.16.5 Provisioning namespace e database Zoon

Creazione del namespace applicativo principale:

```bash
kubectl apply -f ./aks_resources/zoon-namespace.yaml
```

Installazione cluster MongoDB nel namespace Zoon:

```bash
helm upgrade mongodb -n zoon --install \
  oci://harbor.ccoe.activadigital.it/navarcos/mongodb \
  --version 0.4.4 \
  -f ./aks_resources/mongodb.values.yaml
```

Installazione database PostgreSQL Zoon:

```bash
kubectl apply -f ./aks_resources/zoon-services-postgresql.yaml
kubectl apply -f ./aks_resources/zoon-postgresql.yaml
```

---

### 6.16.6 Deploy del motore BPM (JBPM)

Lo script applica lo StatefulSet del motore JBPM:

```bash
kubectl apply -f ./aks_resources/jbpm-statefulset.yaml
```

Sono presenti due componenti commentati (non utilizzati):

```bash
# kubectl apply -f ./aks_resources/kie-server-deployment.yaml
# kubectl apply -f ./aks_resources/workbench-deployment.yaml
```

---

### 6.16.7 Adattamento per nuovi ambienti

Per replicare completamente l’ambiente in un nuovo cluster (es. `hnzoon-cert` o `hnzoon-prod`) è necessario:

1. Preparare un kubeconfig dedicato:  
   - `hnzoon-cert.kubeconfig`  
   - `hnzoon-prod.kubeconfig`

2. Modificare la variabile `KUBECONFIG` nello script:

```bash
export KUBECONFIG="hnzoon-cert.kubeconfig"
```

3. Verificare ed eventualmente aggiornare:
   - file `values.yaml` in `aks_resources` (ingress-nginx, keycloak, mongodb…)
   - hostname, domini ingress (`*.zoon.digital` → domain nuovo)
   - email ACME per certificati (`acmeRegistrationEmail`)
   - configurazioni di rete specifiche del nuovo cluster

4. Rieseguire l’intero script:

```bash
./aks_deployment.sh
```

Questo eseguirà automaticamente provisioning, installazione operator, database, ingress, e infrastruttura applicativa di base.

---

