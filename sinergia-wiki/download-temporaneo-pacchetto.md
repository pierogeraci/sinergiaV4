# Download pubblico temporaneo del pacchetto Sinergia

Questo servizio distribuisce soltanto `sinergia-client-workspace.zip` e
`sinergia-client-workspace.zip.sha256`. Non avvia Java, database, KIE,
front-end o API Sinergia, né fornisce una directory navigabile.
La radice risponde senza contenuto ai controlli di disponibilità.

## Stato e consenso

Preparare il servizio non equivale a pubblicarlo. La pubblicazione avviene
solo quando l'operatore preme **Publish**. Il collegamento pubblico si ricava
dalla pubblicazione effettiva: non sostituire un indirizzo `.replit.dev`
con un indirizzo di produzione inventato.

Chiunque possiede i collegamenti può scaricare i due file durante la finestra
di validità, inclusi i sorgenti Client presenti nello ZIP. I dati applicativi
nel pacchetto rimangono cifrati. La chiave `SINERGIA_TRANSFER_KEY` non viene
letta dal servizio, trasferita o aggiunta all'URL.

Il servizio può consumare risorse di pubblicazione e traffico del piano.
Non viene attivato un servizio esterno di storage a pagamento.

## Preparazione e isolamento

La configurazione di pubblicazione è temporaneamente dedicata a questo
servizio. La `.replitignore` ammette soltanto i suoi file di esecuzione,
la configurazione Replit e l'area esatta dei due file approvati con la ricevuta
privata: i moduli Sinergia, i database, i runtime locali, i test e gli altri
output non vengono caricati come sorgenti di deployment.
I workflow di sviluppo esistenti rimangono invariati.

Il build dedicato recupera esclusivamente lo ZIP e il checksum già approvati,
verifica dimensione e hash e crea una ricevuta con scadenza fissa.
Nel progetto principale può riusare l'archivio originale senza modificarlo;
nel build remoto usa il collegamento sorgente temporaneo. Mantenere attivo
il progetto sorgente fino al completamento di quel recupero.

Il build prepara la copia da aggiungere all'immagine, mai a Git.
Una sorgente non raggiungibile, un file troncato o un hash errato bloccano
la preparazione. Non vengono rigenerati dati o workflow come ripiego.
Se una directory di preparazione esiste già, il comando si ferma anziché
sostituirla o rinnovarne silenziosamente la scadenza.

## Scadenza e accesso

La finestra è di **24 ore dalla preparazione del build**, non dal primo
accesso né dall'avvio del processo. Un riavvio o una partenza a freddo non
rinnova la scadenza. Gli header `Expires` e `X-Download-Expires-At` indicano
il termine effettivo. Dopo il termine, i download rispondono `410 Gone`.
Una connessione ancora aperta viene interrotta al raggiungimento del termine.

Sono ammessi soltanto `GET` e `HEAD` sui due percorsi previsti.
Non esistono upload, percorsi applicativi o accessi liberi al filesystem.
Le risposte richiedono di non conservare copie nelle cache e supportano
intervalli HTTP per download limitati e riprendibili.

## Scaricare e verificare

Dopo la pubblicazione, sostituire `URL_ZIP_PUBBLICO` con l'indirizzo effettivo:

```bash
python3 sinergia-infra/client-workspace/temporary-download/download.py \
  'URL_ZIP_PUBBLICO'
```

Il programma scarica prima il `.sha256` e lo confronta con il valore approvato,
poi trasferisce lo ZIP in intervalli di 16 MiB senza caricarlo interamente
in memoria. Gli intervalli interrotti vengono ritentati senza duplicare byte.
Un errore HTTP, una scadenza, una risposta Range errata o un hash diverso
impediscono la creazione del file finale.

Il risultato si trova in `generated-artifacts/sinergia-client-workspace.zip`,
escluso da Git e dai caricamenti sorgente. Un file finale già presente non
viene sovrascritto. Il programma non estrae, decifra o avvia il contenuto.
Lo script non è un terzo file pubblicato: viene eseguito dal progetto che
lo contiene oppure fornito separatamente al destinatario.

## Revoca e pulizia

Per interrompere subito l'accesso, arrestare la pubblicazione dal pannello
Publishing. In alternativa impostare `enabled` a `false` nella policy e
pubblicare nuovamente: i due percorsi risponderanno `410`.
Modificare solo i file del workspace non cambia un deployment già attivo.

Non eliminare le copie di trasferimento prima che il destinatario abbia
confermato il download. Alla fine eliminare soltanto la copia di verifica
e la preparazione temporanea quando non più utilizzate; conservare lo ZIP
originale. La scadenza degli URL non elimina automaticamente i file
dall'immagine di pubblicazione.

Prima di pubblicare nuovamente l'applicazione Sinergia, sostituire
esplicitamente questa configurazione temporanea e il filtro di caricamento
con la configurazione applicativa corretta: non usare il servizio di download
come configurazione del prodotto.
