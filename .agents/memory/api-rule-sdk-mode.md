---
name: SinergiaSDK in modalità API
description: regole con uso API usano SinergiaSDK ristretto da allow-list; metodi senza controlli disattivati
---
Le regole con uso API ricevono `sinergiaSDK` (interfaccia) avvolto da un'allow-list: attivi solo i metodi che passano da ExternalIntakeService con l'identità della chiave; tutto il resto risponde 500 `SDK_METHOD_NOT_AVAILABLE_IN_API`. La vecchia classe dedicata SinergiaApiSDK è stata eliminata.
**Why:** decisione dell'utente (21/11/2026): «le disattivo nell'uso API» per le funzioni senza ACE/campi scrivibili, un solo SDK.
**How to apply:** un nuovo metodo SDK per le API va aggiunto all'interfaccia, al contesto API e all'allow-list solo se applica ACE del profilo; la regola deve fare cast all'interfaccia, mai a SinergiaSDKImpl. Modello Admin aggiornato da un ChangeUnit dedicato (i ChangeUnit già eseguiti non si rieseguono).
