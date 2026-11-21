# Collaudo manuale dei due servizi API documenti

Sono disponibili due script indipendenti:

- `sinergia-api/scripts/test-documenti-regole.py` chiama `sinergia-api` e le regole
  `ApiCreaDocumento`, `ApiAllegaFileDocumento`, `ApiLeggiDocumento`,
  `ApiScaricaFileDocumento`.
- `sinergia-client-api/scripts/test-documenti-client-api.py` chiama gli endpoint documenti
  nativi di `sinergia-client-api`.

Entrambi generano JSON di prova dai file scelti, creano il Documento, allegano il file,
leggono metadati e allegati e scaricano un allegato. Usano solo Python 3 e la libreria standard.
I log contengono JSON di richiesta e risposta, identificativi, codici HTTP e checksum; non
contengono la chiave API. JSON, file scaricati e log vengono creati con permessi locali `600`.
I log possono contenere dati dei documenti: conservarli e trasmetterli in modo protetto.

## Prima di partire: attività sul server `192.168.2.71`

1. Verificare che siano avviati `sinergia-api`, `sinergia-engine` e `sinergia-client-api`.
   Le porte predefinite sono rispettivamente `8090`, `8085` e `8091`; engine è una dipendenza
   interna, non va esposto al client di test.
2. Configurare un reverse proxy HTTPS autorizzato per inoltrare:
   - `/sinergia-api/` al servizio locale `127.0.0.1:8090`;
   - `/sinergia-client-api/` al servizio locale `127.0.0.1:8091`.
   Entrambi i servizi sono configurati per ascoltare su loopback: non esporre direttamente le
   porte 8090/8091 alla LAN o a Internet senza il proxy e TLS. Se il proxy usa un hostname o
   altre route, passare l'URL corretto con `--base-url`.
   Se sul server si usa Nginx, il proxy deve mantenere il prefisso del context path. Esempio da
   adattare alla configurazione TLS e ai limiti effettivi dell'installazione:

   ```nginx
   location /sinergia-api/ {
       client_max_body_size 12m;
       proxy_read_timeout 300s;
       proxy_pass http://127.0.0.1:8090;
   }
   location /sinergia-client-api/ {
       client_max_body_size 101m;
       proxy_read_timeout 300s;
       proxy_pass http://127.0.0.1:8091;
   }
   ```

   Verificare anche il limite upload effettivo dell'applicazione: il valore predefinito di
   `sinergia-api` è 10 MiB (limite richiesta 12 MiB); per `sinergia-client-api` è 100 MiB.
   L'eventuale configurazione server può modificarli; il proxy non deve imporre un limite più
   basso.
3. Preparare il profilo di servizio dedicato con le autorizzazioni minime sul Documento: creazione
   e scrittura dei campi del JSON, aggiunta di `AssetDocument`, lettura dei campi e degli allegati.
   Il profilo deve poter vedere i documenti che il test leggerà.
4. Emettere **due chiavi distinte**: una chiave di `sinergia-api` con concessione alle quattro
   regole sopra elencate; una chiave per `sinergia-client-api` con i permessi
   `POST /v1/documents/`, `POST /v1/documents/file/`, `GET /v1/documents/` e
   `GET /v1/documents/file/`. Non sono intercambiabili.
   - Per `sinergia-api`, usare Admin → **Chiavi di integrazione** e assegnare le quattro regole.
   - Per `sinergia-client-api`, l'operatore del server emette la chiave con lo script
     `sinergia-client-api/scripts/integration-keys.py`, secondo
     [API acquisizione documenti](../../sinergia-wiki/api-acquisizione-documenti.md). Il registro
     configurato per l'installazione deve essere scrivibile dal servizio.
5. Trasferire le chiavi al computer da cui si lancia il test con un canale sicuro. Salvarle in
   due file separati, accessibili solo all'utente che esegue gli script; non inserirle nel codice,
   nella cronologia della shell o nei log.
6. Dal computer di test, verificare che DNS/firewall permettano HTTPS verso il server. Se è
   consentito solo l'accesso tramite VPN/rete aziendale, collegarsi prima alla rete prevista.

L'installazione locale può avere porte e nomi diversi: non aprirle per far funzionare il test;
configurare invece il reverse proxy e indicare gli URL HTTPS effettivi.

## Eseguire automaticamente 10 casi chiedendo prima i file dal prompt

Il comando `collauda-10` chiede una per una le dieci path locali dei file da allegare. Accetta
anche percorsi con spazi; se un percorso non esiste o non è leggibile, lo richiede di nuovo.
Premendo `q` si annulla. Dopo aver raccolto tutte le path, chiede di digitare esattamente
`COLLAUDA-10` per confermare che sul server verranno creati dieci documenti reali; digitando altro
non invia richieste. La chiave viene letta da `--key-file` oppure richiesta con prompt nascosto.

```sh
python3 test-documenti-regole.py collauda-10 \
  --base-url 'https://192.168.2.71/sinergia-api' \
  --key-file /percorso/protetto/chiave-sinergia-api.txt \
  --output-dir ./test-output/regole-10

python3 test-documenti-client-api.py collauda-10 \
  --base-url 'https://192.168.2.71/sinergia-client-api' \
  --key-file /percorso/protetto/chiave-client-api.txt \
  --output-dir ./test-output/client-api-10
```

Solo dopo la conferma, per ognuno dei dieci file lo script genera un JSON con ID univoco, crea il
Documento, allega il file, legge il Documento e gli allegati, poi scarica l'`assetId` restituito
e confronta SHA-256 e dimensione con il file locale. La sequenza viene eseguita caso per caso:
se la creazione fallisce, i passi dipendenti di quel caso sono saltati; un errore di rete
interrompe il batch e lascia il report parziale.

Nella directory di output trovi i dieci JSON, `manifest.json`, `risultati-collaudo.json` aggiornato
dopo ogni passaggio e la directory `downloads/` con i file scaricati. Il log registra tutte le
chiamate e le risposte, con la chiave oscurata. Al termine lo script restituisce esito OK solo se
tutti e dieci i casi superano i quattro passaggi. `genera-10` è mantenuto come alias di
`collauda-10`.

Le creazioni persistono sul server e possono avviare workflow: lo script non cancella i documenti.
Ogni nuova esecuzione usa ID nuovi e crea altri dieci documenti. `--force` sostituisce solo gli
output locali, non annulla né evita le creazioni sul server. Se uno dei file di output esiste già,
scegliere un'altra directory oppure usare `--force` consapevolmente.

## Copiare gli script sul computer di test

Portare entrambi i file Python sul computer da cui si eseguono i test. Serve Python 3.10 o
successivo; non sono necessarie librerie Python aggiuntive. Su Linux/macOS:

```sh
chmod 700 test-documenti-regole.py test-documenti-client-api.py
mkdir -p logs test-output
```

Gli URL predefiniti sono:

```text
http://192.168.2.71:8090/sinergia-api
http://192.168.2.71:8091/sinergia-client-api
```

Poiché le porte applicative di default sono solo locali sul server, in rete normalmente va
usato l'indirizzo HTTPS del reverse proxy, per esempio:

```text
https://192.168.2.71/sinergia-api
https://192.168.2.71/sinergia-client-api
```

Se il certificato TLS è intestato a un nome DNS, usare quel nome al posto dell'indirizzo IP.

## Eseguire il test con `sinergia-api`

Impostare i percorsi a una chiave API concessa alle quattro regole. I comandi accettano
`--key-file` dopo il sottocomando; se si omette, compare un prompt nascosto. Se il proxy usa
HTTPS, aggiungere a ogni comando `--base-url 'https://HOST/sinergia-api'`.

```sh
python3 test-documenti-regole.py genera-json \
  --file /percorso/locale/documento.pdf \
  --output ./test-output/documento.json

python3 test-documenti-regole.py crea \
  --json ./test-output/documento.json \
  --key-file /percorso/protetto/chiave-sinergia-api.txt
```

Leggere `id_documento` dal JSON creato:

```sh
python3 -c 'import json; print(json.load(open("./test-output/documento.json"))["id_documento"])'
```

Usare quel valore nei passi successivi:

```sh
python3 test-documenti-regole.py allega \
  --file /percorso/locale/documento.pdf \
  --id-documento ID_DOCUMENTO \
  --key-file /percorso/protetto/chiave-sinergia-api.txt

python3 test-documenti-regole.py leggi \
  --id-documento ID_DOCUMENTO \
  --key-file /percorso/protetto/chiave-sinergia-api.txt
```

La risposta di lettura contiene `data.assets`, con l'`assetId` di ciascun allegato. Passarne
uno come `--id-file`:

```sh
python3 test-documenti-regole.py scarica \
  --id-documento ID_DOCUMENTO \
  --id-file GUID_ASSET \
  --output ./test-output/scaricato-regole.pdf \
  --key-file /percorso/protetto/chiave-sinergia-api.txt
```

## Eseguire lo stesso test con `sinergia-client-api`

Usare una chiave separata, autorizzata ai quattro endpoint documenti:

```sh
python3 test-documenti-client-api.py genera-json \
  --file /percorso/locale/documento.pdf \
  --output ./test-output/documento-client-api.json

python3 test-documenti-client-api.py crea \
  --json ./test-output/documento-client-api.json \
  --key-file /percorso/protetto/chiave-client-api.txt

python3 -c 'import json; print(json.load(open("./test-output/documento-client-api.json"))["id_documento"])'

python3 test-documenti-client-api.py allega \
  --file /percorso/locale/documento.pdf \
  --id-documento ID_DOCUMENTO \
  --key-file /percorso/protetto/chiave-client-api.txt

python3 test-documenti-client-api.py leggi \
  --id-documento ID_DOCUMENTO \
  --key-file /percorso/protetto/chiave-client-api.txt

python3 test-documenti-client-api.py scarica \
  --id-documento ID_DOCUMENTO \
  --id-file GUID_ASSET \
  --output ./test-output/scaricato-client-api.pdf \
  --key-file /percorso/protetto/chiave-client-api.txt
```

Per tutti i comandi si può impostare l'URL del reverse proxy con `--base-url`, per esempio:
`--base-url 'https://HOST/sinergia-client-api'`.

## JSON, identificativi e log

- `genera-json` misura il file e calcola SHA-256, così i metadati dichiarati corrispondono al file
  che verrà allegato. Genera un `id_documento` UUID nuovo a ogni esecuzione; si può specificarne
  uno con `--id-documento`. Se si cambia il file dopo la generazione, rigenerare il JSON.
- Il JSON generato contiene campi d'esempio: verificare e adattare `tipo_documento` e le altre
  proprietà ai valori ammessi dall'entità e alle regole aziendali dell'installazione.
- Per un singolo documento restano disponibili i comandi separati `crea`, `allega`, `leggi` e
  `scarica`. Nel batch il GUID usato per il download è l'`assetId` restituito dall'allegato o
  dalla lista `assets`, non `id_documento`.
- Per sicurezza, JSON e file scaricati non vengono sovrascritti se già esistono: scegliere un
  nuovo percorso o aggiungere `--force` al comando che genera o scarica il file.
- Le chiamate fallite restituiscono un codice di uscita diverso da zero. I log dettagliati sono
  creati nella directory `logs/` da cui è stato lanciato il comando; si può specificare il
  percorso con `--log-file`. Non riutilizzare un `id_documento` già creato, a meno che si voglia
  verificare la risposta di duplicato 409.
- Un errore 401/403 indica chiave errata/scaduta o permesso mancante; 404 può indicare che il
  documento o l'allegato non è visibile al profilo della chiave; 409 durante la creazione indica
  spesso un ID già usato. Per gli errori 422 controllare i campi e i metadati del file nel JSON.
