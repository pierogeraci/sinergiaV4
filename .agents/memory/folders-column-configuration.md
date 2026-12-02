---
name: Contratto della configurazione Cartelle
description: Compatibilità degli aggiornamenti parziali e significato dei flag della colonna.
---

La configurazione Cartelle è locale all'entità e distinta dal valore calcolato del percorso. Un oggetto o un'opzione omessi conservano quanto già configurato: non significano ripristino dei default.

**Why:** l'Admin e le integrazioni precedenti non inviano i nuovi metadati; applicare i default prima di recuperare le impostazioni persistite cancellerebbe le scelte dell'amministratore.

**How to apply:** mantenere l'omissione nella conversione delle richieste, risolverla contro la configurazione persistita prima della scrittura e usare i default per entità nuove o legacy prive di impostazioni. Un reset deve inviare esplicitamente le opzioni desiderate.

Il flag `hidden` indica una colonna nascondibile dall'utente, non il contrario di `visible`. Una colonna permanente non può essere inizialmente invisibile.

**Why:** questa è la semantica del selettore di colonne esistente, da preservare per non introdurre configurazioni contraddittorie.

**How to apply:** mantenere separati disponibilità della colonna, visualizzazione iniziale, possibilità di nasconderla e autorizzazione sul valore; nessuno di questi controlli sostituisce gli altri.
