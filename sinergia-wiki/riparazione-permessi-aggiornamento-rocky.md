# Riparazione dei permessi dopo l'aggiornamento del codice

Gli archivi estratti con umask privata possono avere directory `700`.
Il precedente updater ne conservava i metadati: le nuove directory root-owned
non erano leggibili dall'account dei servizi. Il controllo eseguito da root
non rilevava questo problema.

La patch include l'updater corretto e una procedura per completare un
aggiornamento in cui **tutti e tre** i percorsi del codice sono già stati
sostituiti, ma il completamento non è registrato.

Il file di riparazione corretto è utilizzabile anche in `bin/` accanto al vecchio
`update-code.py`: contiene direttamente la normalizzazione dei permessi.
Non richiede che venga sostituito l'updater originale.

Non occorre scaricare di nuovo i servizi o ripetere la sostituzione dei file.
Il rollback del vecchio codice rimane disponibile nel backup originale.

## Uso sul server

Scaricare `sinergia-code-update-permissions-fix.zip` e trasferirlo sul server.
Estrarlo nella cartella del pacchetto, creando la sottocartella separata della
patch. Non sovrascrivere `bin/update-code.py` del vecchio pacchetto: il checksum
di quel pacchetto deve rimanere verificabile.

```bash
unzip sinergia-code-update-permissions-fix.zip
sudo python3 sinergia-code-update-permissions-fix/repair-code-update.py \
  --instance test \
  --backup /opt/sinergia-test/backups/code-update-PERCORSO-ORIGINALE \
  --maintenance \
  --confirm-repair test
```

Sostituire l'ultimo componente del percorso backup con quello effettivo.
Lo script valida istanza, layout e stato del backup originale; verifica i
checksum del codice precedente e acquisisce il blocco esclusivo.

Poi:

- Ferma soltanto i nove microservizi e le due UI dell'istanza.
- Imposta sulle sole directory del codice `755`, sui file `644`, proprietario
  `root:root`, e ripristina le etichette SELinux.
- Verifica la lettura effettiva di JAR e UI usando l'account dei servizi.
- Riavvia i soli servizi applicativi attivi prima dell'aggiornamento originale,
  controllando stato systemd e apertura delle porte.
- Registra il completamento nel backup originale, senza cancellarlo.

Non vengono modificati database, file `/etc/sinergia`, credenziali, chiavi,
runtime, firewall, configurazioni LAN o contenuti degli asset UI.
Non si ferma né avvia KIE, Business Central o Keycloak.

Il riavvio dei microservizi può eseguire le normali sincronizzazioni applicative.
Tenere gli utenti in manutenzione fino al collaudo.

Se la verifica dell'account o l'avvio falliscono, i servizi applicativi sono
lasciati fermi e il backup resta disponibile. Non marcare manualmente lo stato
come completo e non ripetere la sostituzione dei binari.

## Successivi aggiornamenti o rollback dello stesso vecchio pacchetto

La patch contiene anche `update-code.py` corretto. Per usare quello script con
il pacchetto già scaricato:

```bash
sudo python3 sinergia-code-update-permissions-fix/update-code.py \
  --package /PERCORSO/sinergia-rocky-code-update \
  --instance test --maintenance --confirm-update test \
  --rollback /opt/sinergia-test/backups/code-update-PERCORSO-ORIGINALE
```

Questo comando è solo l'esempio di **rollback**, da usare se si decide di
tornare ai binari precedenti; non serve per riparare i permessi.
Anche il rollback applica i permessi corretti ai percorsi del codice.

Le prove automatizzate della patch sono offline: accessi con l'account reale,
avvio nativo e comportamento dell'interfaccia vanno confermati su Rocky.