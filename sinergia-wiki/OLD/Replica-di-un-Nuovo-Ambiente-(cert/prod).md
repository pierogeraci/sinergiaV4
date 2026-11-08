---
title: Replica di un Nuovo Ambiente (cert/prod)
---
## 6.5 Replica di un Nuovo Ambiente (cert/prod)

### 6.5.1 Princìpi generali

La replica completa dell’ambiente hnzoon-dev in un nuovo cluster AKS (es. hnzoon-cert, hnzoon-prod) richiede la duplicazione coordinata di:

- configurazioni AKS
- risorse infrastrutturali Kubernetes
- Application GitOps
- pipeline CI/CD
- valori Helm specifici dell’ambiente

Il processo si basa sulla capacità del repository GitOps di fungere da descrizione dichiarativa dell’ambiente.

### 6.5.2 Componenti da replicare

**Cluster AKS**

- versione Kubernetes
- node pools
- identità (system e user-assigned)
- rete (VNet, subnet, NSG)
- configurazione VPN (se necessaria)

**Risorse infrastrutturali**

Replicare quanto installato via `aks_deployment.sh`:

- ingress NGINX
- cert-manager
- ArgoCD
- operator PostgreSQL (CloudNativePG)
- operator MongoDB
- Keycloak + PostgreSQL
- Mailpit (solo per ambienti non produttivi)
- cluster PostgreSQL e MongoDB per Zoon
- JBPM StatefulSet

**GitOps**

Creare un nuovo repository GitOps copiando:
```txt
hnzoon-dev → hnzoon-cert
```

Aggiornando:

- domini ingress
- tag immagine
- namespace (se cambiano)
- secret e credenziali

### 6.5.3 Adattamenti di configurazione richiesti

I file che tipicamente richiedono modifica:

- `aks_resources/*.values.yaml`
- `argocd_resources/*.yaml`
- Ingress con host come:
    - *-dev.zoon.digital → *-cert.zoon.digital oppure dominio nuovo
- secret non replicabili (password, token JWT, credenziali DB)

### 6.5.4 Pipeline CI/CD

Le pipeline non richiedono modifiche per la replica di un ambiente,  
ma devono pubblicare immagini con tag coerenti.

Ogni ambiente deve avere il proprio repository GitOps configurato nel deploy stage:

```txt
GITOPS_REPO: "zoon-refactoring-infra/hnzoon-cert"
```

### 6.5.5 Attivazione finale tramite ArgoCD

- Si crea la nuova Application ArgoCD, simile a `zoon-dev`.
- La si punta al nuovo repository GitOps.
- ArgoCD sincronizza e distribuisce:
  - namespace
  - operator
  - database
  - microservizi

L’ambiente diventa operativo.