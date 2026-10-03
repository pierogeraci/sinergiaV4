# Verifica e accesso all'installazione Rocky Linux

## Esito comunicato dal server

Il 4 ottobre 2026 l'operatore ha fornito l'output di `doctor` dell'istanza
`test` su Rocky Linux 10.1. Non è una verifica eseguita tramite accesso remoto
dell'Agent al server.

Tutti i quindici servizi risultano attivi e in ascolto:

| Servizio | Porta locale |
|---|---:|
| log-manager | 8080 |
| communicator | 8099 |
| sinergia-user-manager | 8082 |
| sinergia-configurator | 8087 |
| sinergia-entity | 8084 |
| sinergia-client | 8083 |
| sinergia-core | 8088 |
| sinergia-api | 8090 |
| sinergia-engine | 8085 |
| Admin UI | 4200 |
| Client UI | 5000 |
| KIE Server | 18180 |
| Business Central | 18081 |
| PostgreSQL | 15432 |
| MongoDB | 37017 |

Il controllo ha inoltre confermato la query PostgreSQL, le pagine delle due UI,
Business Central e il container KIE. Il provisioning precedente ha verificato
il container `sinergia-workflows_1.0.0` in stato `STARTED` e la definizione
`sinergia.ApprovalProcess` per il tenant `master`.

È un'installazione nuova senza dati storici. Non sono stati creati documenti
o avviate istanze di workflow di prova durante il provisioning.

## Cosa resta da verificare

Il risultato certifica questi controlli di avvio, non il login autenticato,
le schermate interne o un percorso applicativo completo. Il primo accesso
all'Admin UI e la configurazione degli utenti e profili del Client sono
passaggi distinti.

Le correzioni manuali del server non aggiornano automaticamente il pacchetto
originario né il generatore dell'installazione nel repository importato.

## Accesso dal computer dell'operatore

Le applicazioni ascoltano su `127.0.0.1`. Per consultarle da un altro computer,
aprire un tunnel SSH senza esporre ulteriori porte sul server. Sostituire
`UTENTE_SSH` e `SERVER_ROCKY` con il proprio account e l'indirizzo del server.

Eseguire dal computer sul quale si usa il browser:

```bash
ssh -N -o ExitOnForwardFailure=yes -L 4200:127.0.0.1:4200 -L 5000:127.0.0.1:5000 -L 18081:127.0.0.1:18081 -l UTENTE_SSH SERVER_ROCKY
```

Lasciare il terminale aperto e visitare:

- Admin UI: `http://localhost:4200`
- Client UI: `http://localhost:5000`
- Business Central: `http://localhost:18081/business-central/`

Il login iniziale dell'Admin UI è `admin`; quello di Business Central è
`sinergia`. Le password sono quelle casuali generate dall'installer.
L'account iniziale SQL dell'Admin non va considerato automaticamente un utente
Client già completo di profilo.

Le credenziali dell'operatore sono previste in
`/etc/sinergia/test/access.txt`, leggibile solo da root. Se il recupero manuale
non ha ancora creato questo file, completare quel passaggio usando la
configurazione privata già presente, senza rigenerare password o ripetere
il bootstrap. Non inviare in chat il contenuto dei file delle credenziali
o dell'istanza.

## Ripetere il controllo

Sul server:

```bash
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test doctor
```

Non ripetere l'installazione SQL, il bootstrap MongoDB o il provisioning KIE
su questa istanza già inizializzata.