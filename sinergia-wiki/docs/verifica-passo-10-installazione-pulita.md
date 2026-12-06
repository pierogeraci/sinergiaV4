# Passo 10 — collaudo su installazione pulita

Data: 3 ottobre 2026. **Collaudo parziale: non autorizza il passaggio all'ambiente definitivo.**

## Isolamento

- PostgreSQL nuovo: loopback, porta 55433, database `sinergia_acceptance`.
- MongoDB nuovo: loopback, porta 27029, replica set `rsSinergiaAcceptance`.
- KIE: porta 18180, base WildFly e archivio H2 nuovi.
- Dati temporanei: `/tmp/sinergia-acceptance-20261003`.
- Configurazione: `sinergia-infra/local/acceptance-runtime.sh`, caricata dai workflow attraverso `SINERGIA_RUNTIME_CONFIG`.
- Nessun restore, ALTER, rinomina o pulizia dei database precedenti.
- `start-clean-test-dbs.sh` rifiuta directory già inizializzate.
- Questo ambiente è locale e temporaneo, non configurazione di produzione.

## Verifiche superate

1. Installazione PostgreSQL canonica, seed amministratore/widget, verifiche SQL e confronto di 329 colonne JPA.
2. Inizializzazione Mongo da vuoto, replica set, configurazioni e indici.
3. Installazione della libreria condivisa e compilazione/avvio dei nove microservizi.
4. Provisioning tenant `master`, container `sinergia-workflows_1.0.0`, avvio e rilettura reale di `sinergia.ApprovalProcess`.
5. Creazione via API di utenti, gruppo, ruolo, profilo, entità, proprietà, permessi, azioni, job, policy e workflow. Pubblicazione e sincronizzazione: stato `PROCESSED`.
6. Login locale Admin e Client; password errata respinta con 401.
7. Creazione tramite azione SALVA e rilettura del Documento con titolo persistito.
8. Tag associato e riletto.
9. Note e allegati creati e riletti nell'elenco collegato al Documento.
10. Asset binario caricato in GridFS e scaricato con confronto dei byte.
11. Ricerca filtrata sul titolo con risultato atteso.
12. Cartella con contenuto by-reference; creazione figlio, elenco figli, breadcrumb, spostamento dentro cartella e ritorno alla radice.
13. Login reale nel browser per entrambe le UI, senza eccezioni JavaScript durante l'accesso. Admin apre il pannello. Client raggiunge Workplace, ma non completa il caricamento: vedere il blocco sotto.

La suite `scripts/acceptance-smoke.py` ha prodotto 11 PASS. Otto test unitari mirati e due test KIE (compreso quello live, non saltato) sono passati.

## Correzioni emerse

- Controlli negativi nell'initializer Mongo: riconoscere i nomi legacy, non rifiutare i nomi nuovi.
- Dipendenza circolare nello user manager: risoluzione lazy del servizio utenti nel servizio menu.
- Identificatori della definizione entità e delle note: usare l'hex completo sul confine JSON.
- Note/allegati: normalizzare la collection del padre anche nelle scritture, come avviene nelle letture.
- Spostamento alla radice: persistere esplicitamente il padre nullo; un aggiornamento parziale che omette il campo conserva il padre precedente.

Il 409 durante l'assegnazione del primo profilo era causato dalla fixture utente creata già con il ruolo: il flusso di assegnazione lo rifiuta come duplicato. Un utente creato senza ruoli ha completato l'assegnazione e il login. Non è stata modificata questa regola applicativa.

## Gate ancora aperti

- **Blocco Client dopo il login:** Workplace resta in caricamento. Sono stati osservati HTTP 500 su `clients/apps/`, `clients/users/profiles/entities/`, `entities/searchable/`, `items/rules/` e `notifications/unreads/count/`. Non attribuire l'assenza di tab alla sola configurazione dell'app.
- Nel percorso notifiche, lo user manager costruisce una ricerca con `idUserProfile==null`; il parser numerico genera `NumberFormatException: For input string: "null"`. Verificare la proiezione del profilo Mongo nel contesto autorizzativo numerico PostgreSQL e la propagazione degli header attraverso Client → Core → servizi. Non aggirare il problema assegnando un profilo amministratore fisso o rimuovendo i filtri.
- Risolvere gli errori del percorso completo e verificare liste, dettaglio Documento e albero **attraverso l'interfaccia**, non soltanto con chiamate dirette all'Engine.
- Ripetere da UI creazione/modifica, tag, note, allegati e asset embedded. Il test binario diretto non dimostra il salvataggio del pannello asset embedded.
- Verificare un ciclo applicativo completo collegato al workflow: l'avvio/rilettura KIE è provato, ma SALVA usa intenzionalmente il percorso senza avvio workflow.

Finché questi gate restano aperti, il passo 10 non è concluso.

## Evidenze e ripresa

- `/tmp/sinergia-acceptance-20261003/smoke-results.json`
- `/tmp/sinergia-acceptance-20261003/kie-live-test.log`
- `/tmp/sinergia-acceptance-20261003/regression-tests.log`
- Screenshot dei login completati: `ui-5000.png` e `ui-4200.png` nella stessa directory.
- Script API: `scripts/acceptance-api.py`, `acceptance-configure-document.py`, `acceptance-smoke.py`.
- Gli script richiedono lo stack isolato e le fixture già create: non costituiscono ancora un orchestratore riproducibile su un'altra directory vuota.
- Il test KIE live usa `SINERGIA_KIE_INTEGRATION=true SINERGIA_ACCEPTANCE_TEST=true` per questo ambiente; senza il secondo flag conserva il target isolato del passo precedente.
- I tentativi falliti hanno lasciato fixture di prova nel solo database nuovo; non sono state bonificate né usate per mascherare gli errori. I PASS sono stati ottenuti ripetendo le operazioni dopo le correzioni.