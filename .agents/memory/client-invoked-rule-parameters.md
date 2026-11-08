---
name: Regola invocata dal client con parametri propri
description: Canale esistente per far dialogare client e regola a fasi senza aggiungere parametri lungo la catena dei microservizi.
---

## Rule
L'endpoint di esecuzione regole risolve la regola **per nome** ed esegue il codice con la mappa di parametri fornita dal chiamante. Il client può quindi invocare la stessa regola usata da un'azione passandole parametri arbitrari, senza item e senza contesto di workflow. Una regola può perciò essere scritta a fasi: legge un parametro discriminante come prima istruzione e, nella fase "interrogativa", restituisce dati senza produrre effetti.

**Why:** l'esecuzione di un'azione su item attraversa client-ui → client → core → engine, e ogni salto elenca esplicitamente i parametri che inoltra (container, nome azione, processo). Aggiungere un'informazione a quel percorso significa toccare quattro servizi. L'endpoint regole aggira il problema perché il corpo della richiesta è già una mappa libera.

**How to apply:** utile quando serve che sia la regola — non la configurazione dell'interfaccia — a possedere un testo o una decisione da mostrare prima di agire (tipico: la richiesta di conferma di un'operazione distruttiva). La fase interrogativa va controllata **come prima istruzione**, prima di qualunque guardia su SDK o item: in quella chiamata il motore non inietta né item né contesto, quindi i controlli successivi fallirebbero. Attenzione: la fase interrogativa non è autorizzativa e non sostituisce i controlli di permesso della fase reale.

## Trappola correlata: il preAction non poteva annullare
Un preAction che apre una richiesta di conferma è inutile se il suo valore di ritorno viene ignorato dal chiamante: la finestra appare, l'utente annulla, e l'operazione parte lo stesso. Verificare sempre che il punto di esecuzione del codice importato **usi** l'esito per interrompere il flusso, e che lo spinner venga acceso dopo la conferma e non prima, altrimenti gira dietro la finestra modale.
