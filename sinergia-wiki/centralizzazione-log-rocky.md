# Centralizzazione dei log su Rocky Linux

## Scopo e scelte

Raccogliere in un solo punto, consultabile dal browser, i log tecnici di tutti
i servizi dell'istanza Sinergia sul server Rocky Linux 10.1, **senza
modificare il codice applicativo**.

```text
servizi sinergia-test-*  →  journald (persistente)  →  Grafana Alloy  →  Loki  →  Grafana
```

- **journald** riceve già stdout e stderr di ogni unità `sinergia-test-*`.
  È già persistente se il server è stato preparato con `install-os.sh`, con un
  limite di 1 GB. Lo script porta il limite a 4 GB e aggiunge una
  conservazione massima di 30 giorni.
- **Grafana Alloy** legge il journal e tiene solo le unità dell'istanza.
  Raggruppa gli stack trace Java su un solo evento, riconosce il livello
  e maschera credenziali e token.
- **Loki** conserva i log, per 30 giorni di default.
- **Grafana** fornisce la ricerca e una dashboard già pronta.

Il `log-manager` resta dedicato all'audit funzionale (widget Storia): non viene
sostituito né modificato. I file di log Java in `/opt/sinergia-test/data/logs`
restano come copia di emergenza.

Per impostazione predefinita tutti i componenti ascoltano solo su `127.0.0.1`.
Grafana può essere legato a un indirizzo IPv4 del server; l'eventuale apertura
del firewall resta un passaggio esplicito dell'operatore. Lo script non modifica
SELinux e non riavvia i servizi Sinergia.

## Cosa viene installato

| Componente | Versione provata | Porta (solo locale) | Dati | Limite memoria |
| --- | --- | --- | --- | --- |
| Loki | 3.7.9 | 3100 HTTP, 9095 gRPC | `/var/lib/loki` | 1200 MB |
| Grafana Alloy | 1.21.2 | 12345 | `/var/lib/alloy` | 600 MB |
| Grafana OSS | 13.2.4 | 3000 (loopback predefinito; indirizzo configurabile) | `/var/lib/grafana` | 768 MB |

I pacchetti provengono dal repository RPM ufficiale Grafana
(`rpm.grafana.com`), con verifica GPG. Il file `/etc/yum.repos.d/grafana.repo`
limita il repository a questi tre pacchetti. Per default lo script installa
le versioni provate; `--latest` installa le ultime disponibili.

File scritti dallo script, tutti marcati «Generato da install-observability.py»:

| File | Contenuto |
| --- | --- |
| `/etc/systemd/journald.conf.d/zz-sinergia-observability.conf` | journal persistente, 4 GB massimi, 30 giorni, rate limit ampliato |
| `/etc/loki/config.yml` | Loki locale, archivio su filesystem, conservazione e compattazione |
| `/etc/alloy/config.alloy` e `CUSTOM_ARGS` in `/etc/sysconfig/alloy` | lettura del journal, elaborazione, invio a Loki |
| `/etc/systemd/system/{loki,alloy,grafana-server}.service.d/60-sinergia.conf` | limiti di risorse, riavvio, indirizzo di ascolto Grafana |
| `/etc/grafana/provisioning/...` e `/etc/grafana/dashboards/sinergia/` | sorgente dati Loki e dashboard «Sinergia test - Log» |
| `/etc/sinergia/observability/` | password iniziale Grafana (solo root) e `state.json` |

Se un file esiste già con contenuto diverso e senza marcatura, lo script ne
salva prima una copia `*.sinergia-bak-<data>`.

## Prerequisiti

- Accesso sudo al server e istanza `test` già installata.
- Accesso Internet verso `rpm.grafana.com`. In alternativa, RPM scaricati
  altrove e passati con `--rpm-dir`.
- Almeno 10 GB liberi in `/var` (controllato) e circa 2,5 GB di RAM
  disponibile (segnalato se manca).
- Porte 3000, 3100, 9095 e 12345 libere su `127.0.0.1` (controllato).
- SELinux può restare in modalità enforcing.

## 1. Portare lo script sul server

Lo script è autonomo: non dipende dagli altri file del pacchetto. Si trova in
`sinergia-infra/linux/install-observability.py` nel repository e in `bin/` dei
pacchetti di aggiornamento completi.

Dal computer dell'operatore:

```bash
scp install-observability.py UTENTE_SSH@SERVER_ROCKY:/tmp/
```

Sul server:

```bash
sudo install -m 0755 -o root -g root /tmp/install-observability.py /opt/sinergia-test/install-observability.py
```

## 2. Revisione facoltativa delle configurazioni

Senza root e senza modificare nulla, si possono generare i file che verranno
installati:

```bash
python3 /opt/sinergia-test/install-observability.py render --instance test --output /tmp/obs-anteprima
find /tmp/obs-anteprima -type f
```

## 3. Installare

```bash
sudo python3 /opt/sinergia-test/install-observability.py --instance test \
  --grafana-listen-address 192.168.2.70 install
```

L'operazione dura alcuni minuti ed è ripetibile. In ordine, lo script:

1. Controlla sistema, istanza, porte, spazio e memoria, e riporta lo stato
   di SELinux.
2. Configura il journal come persistente. Il suo file ha un nome che lo fa
   applicare dopo quello di `install-os.sh`, quindi i suoi valori prevalgono.
   `systemd-journald` viene riavviato, ma i servizi Sinergia no.
3. Aggiunge il repository Grafana.
4. Prepara utente e configurazione di Loki **prima** di installare il pacchetto.
   L'RPM di Loki avvia subito il servizio: senza questo passaggio partirebbe
   con la configurazione di esempio, in ascolto su tutte le interfacce.
5. Installa `loki`, `alloy` e `grafana`, poi scrive le configurazioni e genera
   la password iniziale di Grafana.
6. Ripristina le etichette SELinux sui percorsi creati e valida le
   configurazioni con i binari installati.
7. Abilita e avvia Loki, Alloy e Grafana in quest'ordine, attendendo che
   ciascuno sia pronto.
8. Esegue la verifica descritta al passo successivo.

`--grafana-listen-address 192.168.2.70` fa ascoltare Grafana sull'IP LAN del
server invece che solo sul loopback. L'indirizzo deve essere assegnato al server.
Senza questa opzione, l'installazione rimane locale e si usa il tunnel SSH.

Codici di uscita: `0` riuscito, `1` verifica con problemi, `2` errore durante
un comando.

## 4. Verificare

```bash
sudo python3 /opt/sinergia-test/install-observability.py --instance test \
  --grafana-listen-address 192.168.2.70 verify
```

La verifica mostra:

- stato e prontezza di Loki, Alloy e Grafana;
- righe ricevute in Loki nell'ultima ora, per servizio;
- occupazione del journal e dei dati Loki;
- valori effettivi di journald, con un avviso se un altro file li sovrascrive;
- contesto SELinux dei processi, atteso `unconfined_service_t`.

Riporta come **PROBLEMA**:

- un servizio fermo;
- nessun log ricevuto;
- journal non persistente;
- dinieghi SELinux per loki, alloy o grafana.

Riporta come **AVVISO**:

- servizi attivi rimasti in silenzio nell'ultima ora;
- messaggi soppressi da journald.

Se compaiono dinieghi SELinux, **non** disattivare SELinux. Raccogliere:

```bash
sudo ausearch -m AVC,USER_AVC -ts today -i | grep -E 'comm=(loki|alloy|grafana)'
```

e condividere l'output, che non contiene password.

## 5. Aprire Grafana

Per consentire l'accesso a tutti i client della rete che raggiunge l'IP LAN del
server, selezionare la zona firewalld associata all'interfaccia LAN:

```bash
sudo firewall-cmd --get-active-zones
```

Aprire la porta TCP 3000 **nella zona LAN**, non necessariamente nella zona
predefinita:

```bash
sudo firewall-cmd --permanent --zone=ZONA_LAN --add-port=3000/tcp
sudo firewall-cmd --reload
```

Poi, da ciascun client della rete, visitare `http://192.168.2.70:3000` e
accedere con l'utente `admin`. La password iniziale si
legge sul server e non va inviata in chat:

```bash
sudo cat /etc/sinergia/observability/grafana-admin.env
```

Dopo il primo accesso, cambiarla dal profilo utente di Grafana, quindi
eliminare il file:

```bash
sudo rm /etc/sinergia/observability/grafana-admin.env
```

Grafana si avvia anche senza il file. Le esecuzioni successive dello script non
generano una nuova password se il database di Grafana esiste già. Se si
riesegue `install` o `verify` con Grafana esposto in LAN, passare di nuovo
`--grafana-listen-address 192.168.2.70`.

In alternativa, mantenere Grafana solo su loopback e usare il tunnel SSH:

```bash
ssh -N -o ExitOnForwardFailure=yes -L 3000:127.0.0.1:3000 -l UTENTE_SSH SERVER_ROCKY
```

Visitare `http://localhost:3000`.

Se la password admin va reimpostata, eseguire il comando sotto. La nuova
password va digitata e confermata con Invio, così non resta nella cronologia
della shell:

```bash
sudo -u grafana /usr/share/grafana/bin/grafana cli --homepath /usr/share/grafana --config /etc/grafana/grafana.ini --configOverrides "cfg:default.paths.data=/var/lib/grafana" admin reset-admin-password --password-from-stdin
```

## 6. Consultare i log

La dashboard **Sinergia → Sinergia test - Log** offre tre filtri:

- **Servizio**, con scelta multipla;
- **Livello**;
- **Cerca**, un'espressione regolare che non distingue maiuscole e minuscole.

I pannelli sono tre:

- errori e avvisi per servizio nel tempo;
- volume di righe per servizio;
- elenco dei log, con lo stack trace completo in un unico evento.

Etichette disponibili:

| Etichetta | Valori |
| --- | --- |
| `instance` | `test` |
| `service` | nome del servizio, es. `sinergia-engine`, `kie`, `postgres`, `mongo` |
| `level` | `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR`, `FATAL` |
| `unit` | unità systemd, es. `sinergia-test-sinergia-core.service` |
| `host` | nome del server |

Esempi da usare in **Explore** (sorgente «Loki Sinergia»):

```text
{instance="test", service="sinergia-engine"}
{instance="test", level=~"ERROR|FATAL"}
{instance="test"} |= "6720f1c2a9b3"
{instance="test", service=~"sinergia-core|sinergia-engine"} |~ "(?i)timeout|refused"
sum by (service) (count_over_time({instance="test", level="ERROR"}[5m]))
```

Non c'è un identificativo di correlazione fra servizi. Per seguire una
richiesta si combinano finestra temporale e valori presenti nel testo, come
l'ID dell'item, l'utente o l'ID dell'istanza di processo.

I livelli di PostgreSQL e MongoDB sono ricondotti alla stessa scala: `LOG`
diventa `INFO` e `WARNING` diventa `WARN`. Le righe senza un livello
riconoscibile, ad esempio i messaggi iniziali della JVM, non hanno
l'etichetta `level`: per vederle tutte lasciare il filtro Livello su *All*.

## Conservazione e spazio

| Dove | Regola di default | Opzione |
| --- | --- | --- |
| Loki | 30 giorni, cancellazione automatica | `--retention-days` |
| Journal | 4 GB o 30 giorni, il primo limite raggiunto | `--journal-max-use`, `--journal-retention` |
| File Java in `/opt/sinergia-test/data/logs` | rotazione propria di Spring Boot | invariata |

Con i livelli di log attuali il volume può essere elevato. Controllare
l'occupazione con `verify` nei primi giorni e, se serve, ridurre il rumore come
indicato sotto.

Per cambiare un valore, rieseguire `install` con l'opzione desiderata, ad
esempio:

```bash
sudo python3 /opt/sinergia-test/install-observability.py --instance test --retention-days 14 install
```

## Ridurre il rumore (facoltativo)

La configurazione inclusa nei servizi registra a livello `DEBUG` i package
applicativi. Alcuni servizi registrano inoltre a livello `TRACE`:

- `org.hibernate.type.descriptor.sql.BasicBinder`, in communicator,
  log-manager, configurator, entity e user-manager;
- `org.keycloak` nell'engine, che registra anche `org.mongodb` a livello
  `DEBUG`.

`BasicBinder` scrive i valori dei parametri SQL, che possono contenere dati
personali.

Per abbassare i livelli senza ricompilare, aggiungere righe ai file
`/etc/sinergia/test/<servizio>.env` e riavviare solo quel servizio:

| Servizio | Righe da aggiungere |
| --- | --- |
| sinergia-engine | `LOGGING_LEVEL_IT_CSA_SINERGIA_ENGINE="INFO"`, `LOGGING_LEVEL_ORG_MONGODB="INFO"`, `LOGGING_LEVEL_ORG_KEYCLOAK="WARN"` |
| sinergia-core | `LOGGING_LEVEL_IT_CSA_SINERGIA_CORE="INFO"` |
| sinergia-client | `LOGGING_LEVEL_IT_CSA_SINERGIA_CLIENT="INFO"` |
| sinergia-api | `LOGGING_LEVEL_IT_CSA_SINERGIA_API="INFO"` |
| sinergia-entity | `LOGGING_LEVEL_IT_CSA_SINERGIA_ENTITY="INFO"` |
| sinergia-configurator | `LOGGING_LEVEL_IT_CSA_SINERGIA_CONFIGURATOR="INFO"` |
| sinergia-user-manager | `LOGGING_LEVEL_IT_CSA_SINERGIA_USER="INFO"` |
| communicator | `LOGGING_LEVEL_IT_CSA_SINERGIA_COMMUNICATOR="INFO"` |
| log-manager | `LOGGING_LEVEL_IT_CSA_SINERGIA_LOG_MANAGER="INFO"` |

Il nome del logger va indicato esattamente: impostare il solo
`it.csa.sinergia` non basta, perché vince il livello del package più
specifico.

Il logger `BasicBinder` contiene maiuscole, che le variabili `LOGGING_LEVEL_*`
non possono rappresentare. Nei cinque servizi che lo usano aggiungere quindi
anche questa riga, con gli apici singoli esterni:

```text
SPRING_APPLICATION_JSON='{"logging":{"level":{"org.hibernate.type.descriptor.sql.BasicBinder":"INFO"}}}'
```

Poi:

```bash
sudo systemctl restart sinergia-test-sinergia-engine
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test status
```

Una reinstallazione o un aggiornamento che rigenera i file `.env` rimuove
queste righe: annotarle e riapplicarle.

## Aggiornare o rimuovere

Per aggiornare le configurazioni, o reinstallare dopo un aggiornamento dello
script, rieseguire `install`. Con `--latest` lo script aggiorna anche i
pacchetti all'ultima versione del repository.

Per fermare e disabilitare Loki, Alloy e Grafana:

```bash
sudo python3 /opt/sinergia-test/install-observability.py --instance test remove
```

`remove` rinomina le configurazioni Sinergia in `*.sinergia-removed-<data>`.
Pacchetti, dati e journal persistente restano. Lo script stampa i comandi
per eliminarli definitivamente, da eseguire solo se si è certi. Se era stata
aperta la porta Grafana in firewalld, `remove` non la chiude: rimuoverla
esplicitamente dalla stessa zona LAN:

```bash
sudo firewall-cmd --permanent --zone=ZONA_LAN --remove-port=3000/tcp
sudo firewall-cmd --reload
```

## Sicurezza

- Chi accede a Grafana vede i log di tutti i servizi. Proteggere la password
  admin e non creare utenti superflui. Registrazione libera e accesso anonimo
  sono disattivati.
- Il mascheramento agisce solo sulla copia in Loki. Copre valori dopo
  `password`, `pwd`, `secret`, `token`, `apikey`, oltre a `Bearer …` e ai JWT.
  È una protezione parziale: formati diversi possono sfuggire. Journal e file
  Java conservano il testo originale.
- Alloy legge il journal tramite i gruppi `systemd-journal` e `adm`.
- L'accesso di rete è disattivato per impostazione predefinita. Se si configura
  l'IP LAN, aprire la porta solo nella zona firewalld dell'interfaccia LAN.
  Tutti i client che raggiungono quell'interfaccia possono vedere la schermata
  di login; solo utenti autenticati vedono i log. Non inoltrare la porta 3000
  dal router verso Internet. Per reti non fidate usare un accesso con HTTPS o
  mantenere il tunnel SSH.

## Limiti e stato della verifica

- Verificato nel workspace con i binari ufficiali delle versioni indicate:
  - configurazioni accettate da `loki -verify-config` e `alloy validate`;
  - pipeline reale Alloy → Loki su righe Spring Boot, WildFly, PostgreSQL
    e MongoDB, con aggregazione degli stack trace, livelli, mascheramento
    e scarto delle unità estranee;
  - Grafana 13.2.4 con sorgente dati e dashboard provisionate, query della
    dashboard riuscite, accesso anonimo rifiutato.
- **Non** verificati sul server Rocky reale: installazione con `dnf`, unità
  systemd, journald persistente, SELinux enforcing e lettura effettiva del
  journal. La prima esecuzione di `install` e `verify` costituisce il
  collaudo: conservare l'output.
- Se Alloy resta fermo più di 72 ore, al riavvio non recupera le righe più
  vecchie, che restano comunque nel journal. Con Loki fermo, Alloy ritenta
  fino a circa 7 giorni.
- Lo stack trace viene riconosciuto dalla riga iniziale con data o orario.
  Righe di formato insolito possono risultare eventi separati.
