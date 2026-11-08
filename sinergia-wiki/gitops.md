# GitOps e gestione dei rilasci

[Indice](README.md) · [Installazione](installazione-ambienti.md)

## Tre categorie di repository

I nomi canonici sono quelli Sinergia/CSA. Host GitLab, registry OCI,
organizzazione, diritti e accessi **da confermare**; usare parametri
assegnati, non URL aziendali ricostruiti.

- **Applicativi**: Java/Angular, configurazioni interne e `.gitlab-ci.yml`.
- **DevOps**: pipeline centralizzate e immagini base/CI condivise,
  script di bootstrap e Helm/YAML.
- **GitOps per ambiente**: manifest applicati da ArgoCD.

Struttura illustrativa, non elenco di directory garantite nel workspace:

```text
sinergia-dev/
  apps/sinergia/
    communicator/       log-manager/       jbpm/
    sinergia-admin-ui/  sinergia-api/      sinergia-client/
    sinergia-client-ui/ sinergia-configurator/
    sinergia-core/      sinergia-engine/   sinergia-entity/
    sinergia-user-manager/                 sinergia-test-cicd/
  infra/sinergia/
    aks_resources/     argocd_resources/
    configMap.yml      keycloak-secret.yml kie-secret.yml
    aks_deployment.sh
```

Secret manifest è un punto di provisioning: non significa committare
valori reali. Usare gestione segreti approvata ed eventualmente riferimenti
cifrati/esterni. Gli ambienti cert/prod hanno repository/configurazioni
dedicati.

## Pipeline

Template descritti: `pipeline-templates/common-stages.yml`,
`full-maven.yml`, `full-npm-gui.yml`; i full template ereditano stage comuni.
Test unitari/integrazione → build Maven/NPM → build/push immagine →
aggiornamento tag nel repository GitOps → riconciliazione ArgoCD.
Runners e Docker-in-Docker sono infrastruttura esterna da verificare.

Esempio non collaudato, `PROJECT_PIPELINE_DA_CONFIGURARE` deve
essere sostituito con un progetto esistente:

```yaml
stages: [test, build, deploy]
include:
  - project: "PROJECT_PIPELINE_DA_CONFIGURARE"
    ref: main
    file:
      - pipeline-templates/common-stages.yml
variables:
  DOCKER_IMAGE_NAME: "$docker_registry/$CI_PROJECT_PATH"
  DOCKER_IMAGE_TAG: "$CI_COMMIT_REF_SLUG-$CI_COMMIT_SHORT_SHA"
```

Nel repository di un servizio importare invece il full template
appropriato (Maven o NPM). Non duplicare tutte le definizioni
né aggiungere il common e il full senza controllare gli include.
Tag illustrativo `develop-0123abcd`; immagine applicativa usa
la base runtime, job CI usa la base strumenti. Versioni Java
dipendono dal modulo: un'immagine Java 8 descritta non compila
automaticamente l'engine attuale.

Variabili del modello di pipeline: `docker_registry`,
`gitlab_registry_user`, `gitlab_registry_password`; repository
destinazione secondo `GITOPS_REPO`/job e permessi minimi.
Segreti a livello gruppo ove autorizzato, masked e protected;
override di progetto espliciti. Login registry con
`--password-stdin`, niente token nei comandi/log.

## Branching e promozione

```text
feature/* → develop → release/* → main
```

Feature da develop; MR verso develop; review/approvazione Maintainer.
Develop protetto, push diretto solo se policy lo permette ai Maintainer.
Release stabilizza candidata; main rappresenta rilascio.
Non associare automaticamente merge a pubblicazione senza gate.

| Branch/evento | Test | Build/push | GitOps |
| --- | --- | --- | --- |
| Feature MR→develop | Previsto | Non previsto nel modello base | Nessuno |
| Develop push/merge | Secondo rules; MR nel modello descritto | Sì | dev |
| Release | Previsto | Richiede rules dedicate | cert se configurato |
| Main | Previsto | Richiede rules dedicate | prod se configurato |

Le fonti discordavano fra test “a ogni commit” e solo MR:
la verità operativa è nei `rules` del template scelto.
Analogamente il tempo di sync indicato come circa tre minuti
non è SLA: dipende da polling, webhook, policy e readiness.

Routing esemplificativo non eseguito:

```bash
case "$CI_COMMIT_BRANCH" in
  develop) ENV=dev ;;
  release/*) ENV=cert ;; # richiede rules e repository cert
  main) ENV=prod ;;      # richiede rules e approvazione produttiva
  *) echo "Branch non supportato"; exit 1 ;;
esac
```

Modello base supportava soltanto develop/main; la riga release
è estensione proposta, non prova di pipeline già configurata.
Aggiornare insieme docker-build, infra-deploy, destinazione GitOps,
tag e accessi. Non dichiarare replica senza modifiche CI.

## ArgoCD

Application segue directory/repository/branch configurati.
Commit manifest → rilevamento differenza OutOfSync → sync manuale
o automatica se abilitata → health/readiness.
Creare una directory non basta se Application/Kustomize/Helm
non la include o non usa discovery ricorsiva.
Synced significa corrispondenza desiderata nel perimetro gestito,
non successo funzionale di ogni chiamata.

Rollback tramite revert ripristina manifest, **non dati** già
scritti, schema migrato o side effect esterni. Coordinare immagini,
contratti e stato dei processi prima del ritorno di versione.

## Onboarding microservizio

1. Repository con build, test e full template corretto.
2. Naming `<nome-servizio>-service`, `<nome-servizio>-ingress`.
3. Directory `apps/sinergia/<nome-servizio>` con deployment.yml,
   service.yml, ingress.yml se necessario, ConfigMap e riferimenti Secret.
4. Immagine/tag, namespace, resource limits, probe, endpoint e dipendenze.
5. Inclusion/discovery nell'Application verificata.
6. MR/test, build autorizzata, manifest GitOps, sync e prova.

Namespace applicativo `sinergia`; tenant jBPM eventualmente
`sinergia-t1`, `sinergia-t2`. ID tenant applicativo è configurazione
separata. Replica ambiente segue [Installazione](installazione-ambienti.md#replica-certprod).

## Pubblicazione documentale

Questo wiki non richiede lo stack applicativo.
La stessa documentazione è mantenuta in Markdown e HTML. **Ogni
aggiornamento deve includere entrambi i formati**, non soltanto
la pagina modificata. I Markdown sono la fonte unica, incluso
il manuale operativo workflow; non modificare gli HTML generati
per introdurre contenuti che mancano nel Markdown.

La generazione richiede le dipendenze Python dichiarate in
`pyproject.toml` (Markdown e Beautiful Soup tramite markdownify).
Non richiede stack, database, accesso remoto o JavaScript.

Il generatore `docs/wiki-riscrittura/genera-html.py` converte
tutti i capitoli e manuali correnti: tabelle, codice, immagini,
indice, navigazione e ancore. Non converte l'archivio.
I diagrammi Mermaid sono conservati integralmente come sorgente
dichiarativo; l'architettura SVG è incorporata nelle pagine.

Il manuale unitario Admin aggiunge un **PDF effettivo**, non soltanto HTML
stampabile: [scaricare il PDF](manuale-admin-sinergia.pdf) oppure leggere
[lo stesso contenuto](manuale-admin-sinergia.md). `--package` lo rigenera
prima degli HTML. Il generatore usa ReportLab, SVG vettoriali e font DejaVu
incorporati; le dipendenze sono dichiarate nel progetto e le istruzioni
riproducibili sono in `docs/manuale-admin/README.md` nel repository.
Il controllo del PDF confronta il testo col Markdown, l'impronta della fonte,
indice/segnalibri, font e coordinate. Il rapporto e la matrice campo/metodo
restano separati in `docs/manuale-admin`, fuori dall'archivio pubblicabile.

Il verificatore `docs/wiki-riscrittura/verifica-wiki.py`
controlla file correnti, hash delle fonti, nomi, link, ancore e
codice delimitato, e fallisce se un HTML manca o non coincide
con il Markdown. Con `--package` rigenera prima gli HTML e
produce un archivio solo dei contenuti pubblicabili.

```bash
# Dopo ogni modifica documentale
python3 docs/wiki-riscrittura/genera-html.py
# Controllo senza riscrivere i file (anche per CI)
python3 docs/wiki-riscrittura/genera-html.py --check
python3 docs/wiki-riscrittura/verifica-wiki.py --self-test
# Test della conversione, dei link e del rilevamento copie divergenti
python3 docs/wiki-riscrittura/test-genera-html.py
# Rigenerazione, verifica e confezionamento in un solo comando
python3 docs/wiki-riscrittura/verifica-wiki.py --package
```

Il pacchetto esclude integralmente materiale sorgente e documenti
di lavoro. Non usare `tar sinergia-wiki` o zip ricorsivo indiscriminato.
Mantenere insieme Markdown, HTML, SVG, il PDF Admin e la specifica OpenAPI JSON.
Aprire `index.html`
per la consultazione HTML offline; i collegamenti fra capitoli
restano HTML, i pulsanti di formato consentono la lettura Markdown.
CSS incorporato, layout mobile e stampa non richiedono CDN.