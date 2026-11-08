# Eliminazione delle entità dal catalogo Client

La proiezione SQL conserva in `jcr_uuid_ent` l'identificativo hex della
definizione engine sincronizzata. Il comando DELETE richiede entrambi gli
header `entityId` e `entityType`, e cerca per identità e organizzazione,
non soltanto per nome.

Ripetere un DELETE già applicato non rimuove una successiva entità omonima.
Un nome non corrispondente all'identificativo trovato viene rifiutato.
Il caricamento automatico delle definizioni esclude quelle cancellate
logicamente prima della conversione ai modelli di dominio.

## Cataloghi precedenti

I record precedenti possono non avere `jcr_uuid_ent`. Non attribuire
automaticamente un'identità in base al solo nome durante una cancellazione.
Prima della riconciliazione:

1. Salvare un backup SQL del catalogo e verificare la definizione engine attiva.
2. Controllare duplicati e riferimenti, comprese configurazioni e componenti.
3. Associare la proiezione conservata alla definizione attiva; eliminare solo
   le copie verificate, preservando le configurazioni.
4. Applicare esplicitamente
   `sinergia-entity/src/main/resources/db/install/entity-catalog-uniqueness.sql`.
   Lo script non bonifica i dati: fallisce se rimangono duplicati.
5. Verificare la sincronizzazione e ripetere il DELETE della vecchia identità:
   la proiezione attiva deve restare invariata.

Il vincolo sul nome per organizzazione è incluso anche nello schema di nuova
installazione. Nessuna migrazione automatica viene eseguita all'avvio.