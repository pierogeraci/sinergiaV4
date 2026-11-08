# Local

## Contesto architetturale
ZoonEngine richiede componenti esterni per funzionare correttamente.  
In locale tali componenti vengono eseguiti tramite **Docker**; è quindi necessario disporre di un contesto Docker funzionante (es. Docker Engine o Docker Desktop).

Componenti tipicamente necessari:
- MongoDB
- Keycloak
- KIE Workbench (Business Central)
- KIE Server
- (opzionale) Mongo Express per ispezione MongoDB

---

## Prerequisiti
- Docker installato e operativo.
- Accesso a un contesto Docker locale (Docker Engine / Docker Desktop).
- Porte locali libere per i servizi esposti dal compose.

---

## Avvio in locale tramite docker-compose (modalità consigliata)

### File docker-compose
Nel progetto è presente un `docker-compose` che avvia i container necessari.

Servizi inclusi:
- `mongodb` (porta `27017`)
- `keycloak` (porta `8000` → `8080` container)
- `kie-wb` (porta `8081` → `8080` container)
- `zoon-kie-server` (porta `8180` → `8080` container)
- `mongo-express` (porta `8082` → `8081` container)

Configurazione MongoDB:
- avvio con `--bind_ip_all`
- **senza** `--replSet`
- healthcheck con ping via `mongosh`
- volume persistente `mongodata:/data/db`

Rete e volumi:
- rete bridge `mongo_net` per i servizi MongoDB e Mongo Express
- volume `mongodata` per persistenza dati MongoDB

### Avvio
Per avviare lo stack:
- eseguire `docker-compose up` dalla directory del progetto contenente il file.

Per arrestare lo stack:
- eseguire `docker-compose down`.

---

## Avvio in locale tramite Docker Desktop e comandi manuali
In alternativa al docker-compose è possibile:
- utilizzare Docker Desktop,
- avviare i container singolarmente da riga di comando.

Questa modalità è utile quando si desidera:
- controllare l’ordine di avvio,
- variare immagini o variabili d’ambiente,
- avviare solo un sottoinsieme dei componenti.

---

## Supporto transazioni MongoDB in locale (opzionale)
Il supporto alle transazioni MongoDB in locale **non è obbligatorio**.

Quando richiesto, è necessario:
- utilizzare un MongoDB avviato in modalità **Replica Set**.

In questo caso è richiesto un container MongoDB configurato con:
- `--replSet <nomeReplicaSet>`
e relativa inizializzazione del replica set dopo l’avvio.
