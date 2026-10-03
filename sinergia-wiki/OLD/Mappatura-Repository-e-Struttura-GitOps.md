## 6.3 Mappatura Repository e Struttura GitOps

La gestione del ciclo di vita applicativo del framework Zoon si basa su una suddivisione chiara tra repository applicativi, repository DevOps e repository GitOps. Questa struttura abilita pipeline centralizzate, immagini Docker condivise e un flusso GitOps affidato ad ArgoCD.

### 6.3.1 Repository applicativi

I microservizi e i frontend Zoon risiedono nel repository principale:

https://git.humanativaspa.lan/zoon-refactoring

La struttura include:

- backend Java (ZoonEngine e microservizi legacy)
- frontend Angular (Client UI e Admin UI)
- configurazioni applicative interne
- file .gitlab-ci.yml minimali che importano i template pipeline centralizzati

### 6.3.2 Repository DevOps

Il repository dedicato agli aspetti DevOps è:

https://git.humanativaspa.lan/zoon-refactoring-infra

Contiene:

- template di pipeline (zoon-utils-infra/pipeline-templates)
- immagini base Docker condivise
- script infrastrutturali (es. aks_deployment.sh)
- configurazioni Helm o YAML utilizzate in fase di bootstrap

### 6.3.3 Repository GitOps

Il repository GitOps dedicato all'ambiente AKS hnzoon-dev è:

https://git.humanativaspa.lan/zoon-refactoring-infra/hnzoon-dev

Struttura diretta utilizzata da ArgoCD:
```txt
hnzoon-dev/
├── apps/
│ └── zoon/
│ ├── communicator/
│ ├── jbpm/
│ ├── log-manager/
│ ├── zoon-admin-ui/
│ ├── zoon-api/
│ ├── zoon-client/
│ ├── zoon-client-ui/
│ ├── zoon-configurator/
│ ├── zoon-core/
│ ├── zoon-engine/
│ ├── zoon-entity/
│ ├── zoon-test-cicd/
│ └── zoon-user-manager/
└── infra/
└── zoon/
├── aks_resources/
├── argocd_resources/
├── configMap.yml
├── keycloak-secret.yml
├── kie-secret.yml
└── aks_deployment.sh
```

### 6.3.4 Ruolo dei repository nel modello GitOps

Repository applicativo: alimenta il build delle immagini Docker.

Repository DevOps: fornisce pipeline e immagini base.

Repository GitOps: contiene manifest Kubernetes versionati e applicati da ArgoCD.

Questo modello garantisce:

- riproducibilità degli ambienti
- audit completo delle modifiche
- allineamento costante fra Git e cluster
- separazione netta tra codice, infrastruttura e configurazione operativa