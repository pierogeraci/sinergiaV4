# Correzione policy delle cartelle — Rocky

Pacchetto unico mirato alla correzione delle policy: contiene l'engine già
compilato e i due script di verifica in sola lettura. Non è il pacchetto
completo di tutti i servizi e delle UI. Non occorre ricomporre parti.

Non sono previste migrazioni o riscritture dei dati. Viene sostituito solo
il JAR dell'engine. Gli altri servizi, le UI e le configurazioni restano
invariati. Il riavvio dell'engine comporta una breve indisponibilità:
eseguire durante una finestra di manutenzione.

Il codice è stato collaudato su Replit, non sul server Rocky.

## 1. Estrarre e verificare

```bash
unzip sinergia-policy-rocky-unico.zip
cd sinergia-policy-rocky
sha256sum -c SHA256SUMS
```

Non proseguire se un checksum non corrisponde.

## 2. Diagnosi prima dell'aggiornamento

```bash
sudo python3 check-policy-history.py test --entity folder \
  --policy-id 6b0d632d4e1f422352d86e5b
```

Lo script usa la configurazione dell'istanza e il driver MongoDB già
installato. Non richiede password negli argomenti. Codice di uscita 1:
ci sono item con riferimenti non risolvibili; 2: errore operativo.
La risoluzione della policy non sostituisce la verifica delle sue ACE.

## 3. Aggiornare soltanto l'engine

I comandi seguenti sono per l'istanza `test`, installata in
`/opt/sinergia-test`. Eseguirli dalla directory estratta.
Verificare prima che il servizio sia attivo e che usi questo JAR:

```bash
sudo systemctl is-active sinergia-test-sinergia-engine.service
sudo systemctl show sinergia-test-sinergia-engine.service \
  --property=ExecStart --value
```

Se il servizio è inattivo o il percorso differisce, non eseguire i
comandi di aggiornamento senza verificare l'installazione.

Creare il backup **prima** di fermare o sostituire il servizio:

```bash
BACKUP="/opt/sinergia-test/backups/policy-engine-$(date +%Y%m%d-%H%M%S)"
sudo install -d -m 700 "$BACKUP"
sudo cp -p /opt/sinergia-test/release/jars/sinergia-engine.jar "$BACKUP/"
echo "Backup da conservare: $BACKUP"
```

Solo se il backup è riuscito, eseguire questi comandi uno alla volta,
fermandosi al primo errore:

```bash
sudo systemctl stop sinergia-test-sinergia-engine.service
sudo install -o root -g root -m 644 sinergia-engine.jar \
  /opt/sinergia-test/release/jars/sinergia-engine.jar
sudo systemctl start sinergia-test-sinergia-engine.service
sudo systemctl status sinergia-test-sinergia-engine.service --no-pager
sudo journalctl -u sinergia-test-sinergia-engine.service -n 80 --no-pager
```

Attendere la conclusione dell'avvio e della sincronizzazione prima del
collaudo nel Client. Ripetere la verifica del punto 2 e controllare le
cartelle con lo stesso profilo utente che prima non le vedeva.

## Ripristino del codice precedente

In caso di errore, usare il percorso di backup stampato sopra.
Nella stessa sessione shell la variabile `BACKUP` è ancora disponibile.
Verificare che punti al backup corretto prima di eseguire:

```bash
sudo test -f "$BACKUP/sinergia-engine.jar"
# Proseguire solo se il comando precedente ha avuto successo.
sudo systemctl stop sinergia-test-sinergia-engine.service
sudo cp -p "$BACKUP/sinergia-engine.jar" \
  /opt/sinergia-test/release/jars/sinergia-engine.jar
sudo systemctl start sinergia-test-sinergia-engine.service
```

Questa procedura ripristina il codice, non i database.
