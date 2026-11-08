## 6.6 Governance del Branching Model

Il progetto utilizza un branching model strutturato per garantire coerenza tra sviluppo, integrazione continua, promozione degli artefatti e deploy negli ambienti gestiti tramite GitOps.

Il branching model definisce i ruoli dei branch e il loro comportamento all’interno delle pipeline CI/CD.

---

### 6.6.1 Tipologia di branch

Il modello prevede le seguenti categorie principali:

| Tipo di branch | Descrizione |
|----------------|-------------|
| `feature/*` | Utilizzato per lo sviluppo di nuove funzionalità o modifiche. Deriva sempre da `develop`. |
| `develop` | Branch principale di integrazione. Contiene il codice consolidato destinato all’ambiente di sviluppo. |
| `release/*` | Branch dedicati alla stabilizzazione di una versione candidata prima della pubblicazione in produzione. |
| `main` | Branch stabile che rappresenta la versione rilasciata in produzione. |

---

### 6.6.2 Flusso di promozione del codice

Il ciclo di promozione standard è il seguente:

```txt
feature/* → develop → release/* → main
```

Descrizione:

- **feature → develop**  
  Il merge avviene tramite Merge Request.  
  L’unico job attivo in questa fase è lo stage *test*.

- **develop → release/***  
  I branch `release/*` vengono creati quando si desidera preparare una versione.  
  Su `develop` avviene la build e il deploy automatico verso l’ambiente di sviluppo.

- **release/* → main**  
  Una volta stabilizzata la release, il merge verso `main` rappresenta la pubblicazione della versione.  
  Questo branch è utilizzato per la generazione del deploy in produzione.

---

### 6.6.3 Comportamento delle pipeline per ogni branch

| Branch | Test | Build Docker | Deploy GitOps | Ambiente di destinazione |
|--------|------|--------------|----------------|---------------------------|
| `feature/*` | Sì (solo su Merge Request verso develop) | No | No | Nessuno |
| `develop` | Sì (su MR) | Sì (su push) | Sì (su push) | `dev` |
| `release/*` | Sì | (richiede regole aggiuntive) | (richiede regole aggiuntive) | `cert` (o altro ambiente di stage) |
| `main` | Sì | (richiede regole aggiuntive) | (richiede regole aggiuntive) | `prod` |

---

### 6.6.4 Relazione con GitOps

Il job `.infra-deploy` determina il repository GitOps da aggiornare in funzione del branch:

```bash
if [[ "$CI_COMMIT_BRANCH" == "develop" ]]; then
  ENV="dev"
elif [[ "$CI_COMMIT_BRANCH" == "main" ]]; then
  ENV="prod"
else
  echo "Unsupported branch: $CI_COMMIT_BRANCH"
  exit 1
fi
```


### 6.6.5 Estensione per nuovi ambienti

Per introdurre nuovi ambienti (ad esempio cert):

Definire un repository GitOps dedicato:

zoon-refactoring-infra/hnzoon-cert

Estendere la logica ENV:
```txt
elif [[ "$CI_COMMIT_BRANCH" =~ ^release\/.* ]]; then
  ENV="cert"
```

Aggiungere le relative regole (rules:) nei job docker-build e infra-deploy.

Con questa estensione, il branching model abilita un ciclo completo:

```txt
feature → develop → release → main → deploy automatizzati in dev, cert e prod
```