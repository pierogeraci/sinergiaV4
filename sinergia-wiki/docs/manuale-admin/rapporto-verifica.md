# Rapporto di verifica — Manuale completo Admin Sinergia

Edizione 1, 4 ottobre 2026. Rapporto separato dal manuale pubblicabile.

## Risultato e consegne

- PDF autonomo: `sinergia-wiki/manuale-admin-sinergia.pdf`, 43 pagine.
- Fonte mantenibile: `sinergia-wiki/manuale-admin-sinergia.md`.
- HTML del medesimo contenuto: `sinergia-wiki/manuale-admin-sinergia.html`.
- Indice wiki aggiornato con collegamento esplicito al PDF.
- Generazione riproducibile e dipendenze: `docs/manuale-admin/README.md`.
- Matrice separata: `docs/manuale-admin/matrice-copertura.md`.
- Pacchetto aggiornato: `docs/wiki-riscrittura/sinergia-wiki-pubblicabile.zip`.

L'opera mantiene la numerazione 1–9 e 8.1–8.8 richiesta. Comprende il caso
documentale fittizio, procedure di creazione/modifica/associazione/salvataggio
ed eliminazione dove disponibili, campi condizionali e tecnici, conseguenze
Client, otto classi Java complete e frammenti commentati per SDK/notifiche.
Il capitolo 9 include approvazione e rifiuto, mapping BPMN e checklist,
distinti dalla configurazione Admin del capitolo 8.8.

## Verifiche eseguite

| Controllo | Evidenza | Esito |
|---|---|---|
| Ordine e numerazione | Intestazioni Markdown confrontate con 17 capitoli/sottocapitoli richiesti | Conforme |
| Campi/form/DTO/modelli | 825 righe di copertura nominale, 106 fonti correnti identificate e improntate | Nessuna voce nominale mancante |
| SDK | Tutte le 31 firme pubbliche, inclusi overload, confrontate con capitolo 5 | Presenti |
| Regole | Janino cook di otto classi complete: sette tipologie e rifiuto aggiuntivo | Compilate; costruttore e run(Map) trovati |
| Paragrafi/tabelle/codice PDF | Estrazione e confronto di paragrafi, celle, voci e linee codice con Markdown | Nessun testo mancante |
| Sincronizzazione PDF | SHA-256 della fonte inserito nei metadati, confrontato dal verificatore | Coincidente |
| Indice e segnalibri | 17 bookmark gerarchici, 34 collegamenti interni dell'indice | Conforme |
| Font | Sans, Sans Bold, Mono effettivamente incorporati | Conforme |
| Area utile PDF | Coordinate di tutte le parole estratte confrontate con margini sicuri | Nessun testo fuori area |
| Schemi | Tre SVG locali convertiti in grafica PDF vettoriale; nessun Mermaid residuo | Conforme |
| HTML | 33 pagine allineate al Markdown | Sincronizzate |
| Test generatore HTML | Cinque test automatici e self-test verificatore wiki | Passati |
| Test manuale PDF | Cinque test: testo/font/inventario/pacchetto/esempi correnti | Passati |
| Riproducibilità | Seconda generazione con input invariati e confronto SHA-256 | PDF byte-identico |
| Link locali/pacchetto | 1.921 link controllati, 72 file pubblicabili | Nessun errore |
| Nomenclatura pubblicabile | Markdown/HTML/SVG/JSON e testo/metadati PDF | Zero nomi vietati |
| Archivio OLD | Elenco e hash di 45 file confrontati con baseline | Invariato |

La matrice ha sovrapposizioni fra HTML, form TS, DTO e modello: 825 righe
non equivalgono a 825 controlli visibili. La verifica di presenza dei nomi
non certifica da sola la semantica. La stesura è stata confrontata con form,
servizi, enum, mapper, invocazioni e implementazioni; gli hash sono
evidenza dello snapshot, non una prova automatica di completezza narrativa.

## Controllo visivo

Ispezionate copertina e indice; pagine di apertura di tutti i capitoli e
sottocapitoli; ultima pagina; diagrammi di componenti, dati e approvazione;
tabelle di utenti/tipi/SDK/configurazione e pagine con codice.
Le anteprime di verifica sono in `docs/manuale-admin/anteprime`, non nel
pacchetto pubblicabile. Sono state controllate leggibilità, ripetizione
dell'intestazione delle tabelle, margini, assenza di tagli e separazione
degli elementi. Il confronto del testo è sull'intero PDF, non soltanto
sulle pagine ispezionate visivamente.

## Contraddizioni e limiti descritti, non corretti

1. Principal RULE/COMPONENT: catalogo/template non equivalgono a una
   risoluzione dinamica operativa del matcher. L'esempio principal è
   illustrativo, non una configurazione sicura proposta.
2. Accessi diretti entityaction/executeAction: non si presume la medesima
   autorizzazione dell'azione standard su item. La verifica resta aperta.
3. Validation: il servizio accetta lista di stringhe; una risposta intera
   null vale nessun messaggio, mentre elementi null/non-stringa/vuoti sono
   errori tecnici. I template con oggetti di errore non sono il contratto
   accettato. L'esempio è stato adattato ai sorgenti.
4. Title: stringa non vuota della regola prevalente, null/blank con fallback
   alle proprietà; non-stringa ed eccezioni bloccano la scrittura.
5. Include discendenti: divergenza includeDiscendant UI / includeDescendants
   DTO/mapper; non garantita dall'attuale toggle.
6. Proprietà: il toggle etichettato createAction è legato a tableColumn nel
   template corrente; non promettere una capability indipendente operativa.
7. Job: removeSelected può rimuovere tutti i chip invece del solo scelto;
   controllare l'intera lista prima di salvare.
8. Mail: sendGenericMail non inoltra il testo e
   sendMailTemplate(UserModel,...) non inoltra il template; documentati
   come limiti, senza modificare servizi.
9. Values: parametri diversi fra lookup e availableValues; quest'ultimo
   fornisce solo tenantId, WEAKREFERENCE richiede Item, non stringhe.
10. Layout: coordinate reali row/startingCol/endingCol su griglia 12 colonne,
    non sizeX/sizeY; sezioni/accordion e dispositivi distinti.

Nessun cambiamento funzionale ai servizi, alle UI, all'SDK o alle
autorizzazioni è stato effettuato. Durante il confezionamento sono state
corrette soltanto due descrizioni pubblicabili preesistenti con nomenclatura
vietata e lo script sorgente REST è stato escluso dal pacchetto. La
specifica OpenAPI non ha cambiato percorsi, parametri o schemi operativi.
Il verificatore ora ispeziona esplicitamente il PDF canonico e la
specifica JSON nominata; non ammette genericamente qualsiasi binario.

## Prove non eseguite

Nessun backend/stack, database, Business Central o KIE è stato avviato per
la redazione. Nessun utente reale è stato creato; nessun dato è stato
mutato; nessuna email o notifica reale è stata inviata. Non sono stati
eseguiti deploy, installazioni, restore o migrazioni.

La compilazione usa il classpath del JAR locale già esistente, identificato
con SHA-256 in `esito-esempi.json`; non ricostruisce l'intero stack e non
invoca run. Conferma simboli/sintassi Janino e firme reflection, **non**
il ritorno osservato su dati runtime, la protezione degli endpoint o il
mapping KIE. I frammenti SDK/mail non sono classi autonome compilate.

Le procedure di prova positiva/negativa del manuale sono checklist per un
futuro collaudo isolato e autorizzato, non risultati applicativi certificati.
La UI Admin autenticata non è stata verificata in browser. Per l'HTML
documentale è stata usata soltanto una consultazione statica temporanea,
senza cambiare workflow/preview del prodotto o il Mockup Sandbox.

## Dati riproducibili

Le impronte e i conteggi finali sono in `esito-verifica.json`,
`fonti-correnti.json` ed `esito-esempi.json`. Il comando completo è:

```bash
python3 docs/wiki-riscrittura/verifica-wiki.py --package
python3 docs/manuale-admin/verifica-manuale.py --render
python3 docs/manuale-admin/compila-esempi.py \
  --java-home sinergia-infra/linux/cache/jdk24
```

Per una futura edizione rinnovare il controllo visivo e operativo invece
di riportare automaticamente come attuali gli esiti di questa edizione.