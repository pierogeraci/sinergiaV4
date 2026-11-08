---
title: 6. 2 GitOps & Pipeline
---


## 6.2.1 Introduzione
Questa documentazione descrive la struttura DevOps implementata per il progetto Zoon di HNDigee, basata su pipeline CI/CD centralizzate, immagini Docker condivise e GitOps tramite ArgoCD.

## 6.2.2 Informazioni generali

### Repositories del codice applicativo
- https://git.humanativaspa.lan/zoon-refactoring

### Repository DevOps (pipeline e immagini base)
- https://git.humanativaspa.lan/zoon-refactoring-infra

#### Pipeline centralizzate
- https://git.humanativaspa.lan/zoon-refactoring-infra/zoon-utils-infra/-/tree/main/pipeline-templates

#### Immagini base
- https://git.humanativaspa.lan/zoon-refactoring-infra/zoon-ms-baseimage
- https://git.humanativaspa.lan/zoon-refactoring-infra/zoon-cicdutils-image

### Continuous Delivery
Gestita tramite ArgoCD, accessibile solo via port-forward dal cluster.

### Cluster Kubernetes su Azure AKS
- Nome: **hnzoon-dev**
- Versione Kubernetes: **AKS v1.31.9**
- Node pools:
  - Userpool  
    - 2 × Standard_D4ads_v5 (4 CPU, 16GB)
  - Agentpool  
    - 3 × Standard_D2ds_v5 (2 CPU, 8GB)

---

## 6.2.3 Pipeline CI: Struttura e utilizzo

Le pipeline sono centralizzate nel repository DevOps per garantire uniformità e coerenza.

### 6.2.3.1 Percorso pipeline
Disponibili in:  
[https://git.humanativaspa.lan/zoon-refactoring-infra/zoon-utils-infra/pipeline-templates  ](https://git.humanativaspa.lan/zoon-refactoring-infra/zoon-utils-infra/-/tree/main/pipeline-templates) (branch `main`)

### 6.2.3.2 Template disponibili
- **full-maven.yml** — pipeline completa per progetti Java
- **full-npm-gui.yml** — pipeline completa per progetti Angular

entrambi ereditano da **common-stages.yml**

## 6.2.3.3 Funzionalità dei template
- Test automatizzati:
  - test unitari
  - test di integrazione
- Build applicativa:
  - Maven per il backend
  - NPM per il frontend
- Creazione e push delle immagini Docker nel registry interno GitLab
- Aggiornamento dei manifest GitOps per Continuous Deployment tramite ArgoCD

### 6.2.3.4 Branching model e flusso pipeline

#### 6.2.3.4.1 Rami principali
- **develop**
  - protetto
  - solo i Maintainer possono fare push diretto
  - i Developer possono contribuire solo via Merge Request
- **feature/**\*  
  - derivati da develop

#### 6.2.3.4.2 Flusso operativo
1. Lo sviluppatore crea un branch `feature/<nome-feature>` da develop.
2. Sviluppa e committa; ad ogni commit viene eseguito lo stage di test:
   - verifica della build
   - per `zoon-engine` vengono eseguiti gli unit test reali
3. Quando la feature è pronta, viene aperta una Merge Request verso develop.
4. Il Maintainer verifica, approva e mergia.
5. Un merge o push su develop attiva:
   - *build*: creazione e push immagine Docker
   - *deploy*: aggiornamento manifest GitOps
6. ArgoCD riconcilia lo stato Git con il cluster.


## 6.2.4 Continuous Delivery tramite GitOps

### Repository GitOps
- https://git.humanativaspa.lan/zoon-refactoring-infra/hnzoon-dev

ArgoCD monitora la directory:
- `apps/zoon/`

### 6.2.4.1 Cluster di destinazione
ArgoCD opera sul cluster **hnzoon-dev**.  
Accesso via port-forwarding (pod port 80 - local port random)

### 6.2.4.2 Funzionamento
1. Lo stage *deploy* aggiorna i manifest Kubernetes con il tag dell’immagine (`$DOCKER_IMAGE_TAG`).
2. ArgoCD rileva la modifica nel repository GitOps.
3. ArgoCD sincronizza lo stato e applica le modifiche al cluster.

---

## 6.2.5 Struttura base del file .gitlab-ci.yml

```yaml
stages:
 - test
 - build
 - deploy

include:
 - project: zoon-refactoring-infra/zoon-utils-infra
   ref: main
   file: [ pipeline-templates/common-stages.yml ]

variables:
 DOCKER_IMAGE_NAME: "$docker_registry/$CI_PROJECT_PATH"
 DOCKER_IMAGE_TAG: "$CI_COMMIT_REF_SLUG-$CI_COMMIT_SHORT_SHA"
```

### 6.2.5.1 Integrazione nei repository applicativi
Ogni repo include un `.gitlab-ci.yml` minimale che importa il template centralizzato.

```yaml
include:
 - project: zoon-refactoring-infra/zoon-utils-infra
   ref: main
   file:
     - pipeline-templates/<tipologia>.yml
```

Tipologie possibili:
- Angular: `full-npm-gui.yml`
- Maven: `full-maven.yml`

### 6.2.5.2 Test Stage
Eseguito solo per Merge Request da `feature/*` a `develop`.

### 6.2.5.3 Docker Build & Push Stage
Eseguito solo su push o merge in develop.  
L’immagine viene pubblicata nel Container Registry del progetto GitLab.

Esempio tag:
- `develop-f5a87e32`

### 6.2.5.4 Deploy Stage
Aggiorna il repository GitOps `hnzoon-dev` con il tag dell’immagine.  
ArgoCD applica la modifica entro circa 3 minuti.

---

## 6.2.6 Variabili CI/CD e gestione dei secret

Le variabili sensibili sono definite a livello del gruppo GitLab `zoon-refactoring`.

### 6.2.6.1 Variabili disponibili
- `docker_registry` — registry Docker
- `gitlab_registry_user` — utente registry
- `gitlab_registry_password` — password/token (masked)

### 6.2.6.2 Best practice applicate
- Secret definiti a livello gruppo per evitare duplicazioni
- Variabili sensibili masked e protected
- Nessun secret committato
- Token con permessi minimi
- Uso di `--password-stdin` per evitare esporre il secret nei log

Nota: i template (full-maven, full-npm-gui e common-stages) presuppongono questi nomi.  
Per override, è necessario ridefinire le variables nel progetto.

---