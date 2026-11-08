## 6.4 Onboarding e Gestione dei Microservizi

Il processo di onboarding di un nuovo microservizio nel framework Zoon segue uno schema coerente supportato da GitLab CI e ArgoCD.

### 6.4.1 Struttura minima richiesta nel repository del microservizio

Ogni repository deve includere un file `.gitlab-ci.yml` minimale:

``` yaml
include:
  - project: zoon-refactoring-infra/zoon-utils-infra
    ref: main
    file:
      - pipeline-templates/full-maven.yml
```

oppure per front end:

```yaml
include:
  - project: zoon-refactoring-infra/zoon-utils-infra
    ref: main
    file:
      - pipeline-templates/full-npm-gui.yml
```

Il template importa automaticamente:

- stage di test
- build dell’immagine
- push al container registry
- aggiornamento del repository GitOps

### 6.4.2 Aggiunta del microservizio nel repository GitOps

Per rendere il microservizio distribuibile tramite ArgoCD, è necessario aggiungere una directory dedicata in:

```txt
apps/zoon/<nome-servizio>/
```

Generalmente contiene:

- deployment.yml
- service.yml
- eventuale ingress.yml
- eventuali configMap.yml o secret.yml

ArgoCD rileverà automaticamente la presenza del microservizio e lo includerà nel ciclo GitOps.

### 6.4.3 Flusso operativo completo

- Commit nel repository applicativo.
- Pipeline:
  - esegue test  
  - costruisce e push dell'immagine Docker  
  - aggiorna il tag dell’immagine nel repository GitOps  
- ArgoCD entra in stato OutOfSync.
- Sincronizzazione automatica o manuale.
- Microservizio aggiornato in cluster con immagine versione `develop-<sha>`.

### 6.4.4 Convenzioni di naming

Per coerenza fra ambienti e servizi:

i namespace seguono lo schema:

- `zoon` (ambiente develop iniziale)
- `zoon-t1`, `zoon-t2`, ... (tenant per istanze jbpm) 

i servizi seguono il pattern:

```txt
<nome-servizio>-service
```

gli ingress adottano:

```txt
<nome-servizio>-ingress
```