# Kubernetes – Develop

## Contesto architetturale
L’ambiente **Kubernetes – Develop** rappresenta un ambiente **fully running** e condiviso, nel quale:
- tutti i componenti del sistema sono attivi contemporaneamente;
- non esistono componenti opzionali;
- l’intero ecosistema applicativo è disponibile per sviluppo, integrazione e verifica funzionale.

L’ambiente include:
- ZoonEngine;
- microservizi legacy;
- componenti esterni (MongoDB, Keycloak, JBPM / KIE);
- applicazioni client Angular (Client UI, Admin UI).

---

## Componenti attivi nell’ambiente Develop
In ambiente Kubernetes – Develop sono sempre presenti e operativi:
- ZoonEngine;
- Zoon API;
- Zoon Client;
- Zoon Admin UI;
- Zoon Client UI;
- JBPM / KIE Server;
- MongoDB;
- Keycloak;
- microservizi legacy necessari al funzionamento della piattaforma.

L’applicazione interagisce esclusivamente con **servizi reali**, non mockati.

---

## Modalità di deployment
Il deployment dei componenti in ambiente Develop avviene tramite:
- manifest Kubernetes;
- pipeline di build e deploy automatizzate.

I container applicativi sono costruiti e distribuiti in modo coerente con gli ambienti successivi (test / produzione).

---

## Test automatici
I test automatici:
- sono eseguiti **in pipeline GitLab**;
- utilizzano **Docker-in-Docker**;
- avviano i container necessari al runtime dei test.

L’ambiente Kubernetes – Develop non è utilizzato per l’esecuzione diretta dei test automatici, ma come ambiente di integrazione continua e verifica manuale/assistita.

---

## Accesso ai servizi tramite Ingress
L’accesso ai principali componenti applicativi avviene tramite **Ingress pubblici**, esposti sull’indirizzo IP:

- `9.223.203.58`

### Ingress disponibili

#### JBPM
- `https://jbpm-dev.zoon.digital/` ⇢ `jbpm:8080`

#### Zoon Engine
- `https://zoon-engine-dev.zoon.digital/` ⇢ `zoon-engine-service:80`

#### Zoon API
- `https://zoon-api-dev.zoon.digital/` ⇢ `zoon-api-service:80`

#### Zoon Client
- `https://zoon-client-dev.zoon.digital/` ⇢ `zoon-client-service:80`

#### Zoon Client UI
- `https://t1-zoon-clientui-dev.zoon.digital/` ⇢ `zoon-client-ui-service:80`
- `https://t2-zoon-clientui-dev.zoon.digital/` ⇢ `zoon-client-ui-service:80`

#### Zoon Admin UI
- `https://zoon-adminui-dev.zoon.digital/` ⇢ `zoon-admin-ui-service:80`
- `https://t1-zoon-adminui-dev.zoon.digital/` ⇢ `zoon-admin-ui-service:80`
- `https://t2-zoon-adminui-dev.zoon.digital/` ⇢ `zoon-admin-ui-service:80`

---

## Accesso ai componenti non esposti
Per i componenti **non esposti tramite Ingress** (ad esempio microservizi interni o servizi di supporto), è possibile lavorare tramite:

- **kubectl port-forward**

Questa modalità consente:
- accesso diretto a servizi interni del cluster;
- debug e verifica puntuale dei microservizi;
- utilizzo di tool locali senza modificare la configurazione del cluster.

---

## Differenze rispetto all’ambiente Local
Rispetto all’ambiente Local:
- tutti i componenti sono già attivi e condivisi;
- non è necessario avviare container manualmente;
- l’accesso ai servizi avviene tramite Ingress o port-forward;
- l’ambiente è progettato per lavoro collaborativo e integrazione continua;
- la configurazione è interamente gestita tramite Kubernetes.

---

## Ambito di utilizzo
L’ambiente Kubernetes – Develop è utilizzato per:
- sviluppo applicativo integrato;
- verifica end-to-end delle funzionalità;
- test manuali e di integrazione tra componenti;
- validazione delle configurazioni Kubernetes prima del passaggio agli ambienti successivi.
