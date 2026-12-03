---
name: Convivenza delle versioni workflow
description: Separare identità del processo in esecuzione e versione corrente delle configurazioni autorizzative.
---

Un cambio di workflow predefinito non deve migrare gli item esistenti. Nodi e
binding devono appartenere al container e al processo persistiti sull'istanza;
il default vale solo per le nuove creazioni. Se la configurazione corrispondente
è assente o ambigua, negare anziché usare il default.

**Why:** ripristinare soltanto container e processo prima dell'azione non basta:
passare i nodi del nuovo default all'SDK o al riallineamento può cancellare la
policy del task successivo della vecchia istanza.

**How to apply:** mantenere configurati i workflow ancora utilizzati e provare
la convivenza con ID dei nodi ed etichette distinti fra le versioni: un diagramma
identico non dimostra che sia stata scelta la versione corretta.

La policy resta quella del nodo dell'istanza, ma va risolta nell'entità corrente,
non usando l'ID modello storico dell'item.

**Why:** il versionamento trasferisce le relazioni delle configurazioni alla
nuova entità; il vecchio ID può ancora leggere il documento storico ma non
supera la verifica di appartenenza della policy.

**How to apply:** scegliere l'entità corrente dal contesto verificato dal server,
mai dal payload, preservando la policy del nodo invece di ricadere sul nodo
iniziale o sul nuovo workflow predefinito.

Il salvataggio sostitutivo di un workflow resta bloccato finché sono aperte
pratiche o istanze nel suo container, anche per modifiche apparentemente
cosmetiche. Per una nuova versione usare un container distinto e cambiare solo
il default; non migrare automaticamente gli item.

**Why:** congelare la configurazione in uso evita di cambiare implicitamente
nodi, policy o binding delle pratiche precedenti. La scelta è conservativa:
nessuna istanza deve dipendere da una configurazione sostituita.

**How to apply:** non introdurre eccezioni «solo etichetta» nel salvataggio
sostitutivo senza separare prima gli aggiornamenti realmente non distruttivi.
Un controllo non disponibile deve negare l'operazione, non autorizzarla.

Il cambio del solo default è sempre consentito, anche con istanze aperte:
l'utente lo ritiene un requisito (le istanze proseguono col workflow di avvio).
Segnalazioni di «default bloccato» vanno prima confrontate con errori generici
di salvataggio dell'entità.

Lacuna nota (dicembre 2026, non corretta): i Business rule task cercano nodo e
regola nel workflow default corrente invece che in quello dell'istanza.

**Why:** dopo un cambio di default una vecchia istanza può fallire sul rule
task o eseguire la regola della nuova versione.

**How to apply:** ogni lettura di nodi per un'istanza esistente deve passare
dalla risoluzione per container e processo, mai dal default.
