---
name: Regola che sostituisce il salvataggio
description: Come la regola configurata sull'entità rimpiazza la persistenza built-in dell'azione SALVA, e i vincoli da rispettare.
---

Quando l'entità ha una regola di creazione/salvataggio configurata, l'azione di tipo SALVA non esegue
più la persistenza interna: la regola salva al posto suo, chiamando il metodo di salvataggio esposto
dall'SDK. Se la regola non è configurata si usa il percorso interno.

**Why:** scelta esplicita dell'utente fra tre opzioni. Sono state scartate sia l'idea di un marcatore
separato sulle regole di salvataggio, sia il fallback automatico al percorso interno quando la regola
non salva. Non reintrodurre il fallback: se una regola non persiste, resta solo un warning a log.

**How to apply:**
- Il percorso interno e quello dell'SDK devono restare **un solo** blocco di codice condiviso. L'SDK
  storicamente saltava tre passi che il percorso interno faceva: merge dei soli campi dati sul
  documento già persistito, conferma degli allegati in sospeso, allineamento degli identificativi.
  Duplicare la logica li fa divergere di nuovo.
- L'autorizzazione (policy/ACE del nodo di workflow) va verificata **prima** della biforcazione e vale
  per entrambi i rami: la regola decide *come* salvare, non *se* l'utente è abilitato.
- Il campo di configurazione riusato si chiama ancora `securityRuleId` nei dati persistiti e nei DTO.
  Cambiare solo le stringhe tradotte. Rinominarlo invaliderebbe le configurazioni già salvate.
- Restituire un item dalla regola **non** significa averlo salvato: la verifica di persistenza va fatta
  sugli identificativi in entrambi i rami, non solo quando la regola restituisce qualcosa di diverso.

**Trappola sui dati:** riusare un campo di configurazione preesistente cambiandone la semantica fa
emergere di colpo i valori segnaposto che nessuno aveva mai notato, perché prima venivano ignorati.
Qui quasi tutte le entità puntavano allo stesso template di esempio, che non compilava nemmeno e non
salvava nulla: ogni salvataggio rispondeva 500. Prima di attivare un campo dormiente, ispezionare che
valori contiene già in tutti i documenti.

## Confine fra persistenza e avvio del workflow

Mantenere `sdk.saveItem` come sola persistenza. L'avvio automatico del workflow dopo
la prima SALVA standard del Client è un'orchestrazione dell'azione, non una nuova
semantica implicita dell'SDK. Non avviare istanze su item storici al semplice Salva.

**Why:** le regole possono orchestrare già un avvio esplicito; cambiarne la semantica
può duplicare le istanze. Avviare un workflow su un item storico esegue anche le regole
automatiche configurate, quindi non è una semplice correzione della visualizzazione.

**How to apply:** preservare questo confine nelle modifiche al salvataggio; per
inserire nel workflow un item esistente ottenere un consenso esplicito prima di eseguirne le regole.
