---
name: Catena delle notifiche interne
description: Perché le notifiche interne engine→core→user-manager possono fallire in silenzio e quali invarianti mantenere.
---

# Catena delle notifiche interne

## Identità autorevole delle caselle

Le notifiche restano in PostgreSQL, ma il destinatario deve essere il profilo engine
nel suo tenant, senza dipendenza da profili numerici SQL. Profili mancanti o non
autorizzati devono dare errore, non uno zero simulato. Non riassegnare gli storici.

**Why:** l'utente ha approvato questa scelta perché i profili realmente usati dal
Client possono non avere alcuna riga nello specchio SQL.

**How to apply:** verificare JWT e appartenenza sui record correnti dell'engine a
ogni accesso, inclusi ricerca e mutazioni. I default iniettati dal filtro locale
non sono identità: escluderli dagli endpoint di verifica. La catena `/public/**`
dell'engine ignora i Bearer token e non va usata per questi endpoint.

Il pannello notifiche del Client UI **legge soltanto** notifiche già persistite: non ne crea.
Chi le crea è una regola o un'azione lato engine. Se il pannello è vuoto, il problema è quasi
sempre a monte, nella catena di scrittura, non nella UI.

## Regola 1 — il DTO viaggia serializzato, quindi il nome del campo è il contratto

Ogni hop della catena ha la **sua** copia del DTO della notifica. Non c'è un modulo condiviso che
imponga i nomi. Se un solo hop rinomina un campo, Jackson lo ignora silenziosamente: la notifica
arriva comunque, ma priva di quel dato, e nessuno logga un errore.

Il campo che identifica l'item ha causato esattamente questo: un hop lo chiamava in un modo e gli
altri due in un altro, quindi le notifiche arrivavano senza link all'item.

**Why:** nessun test attraversava più di un microservizio, quindi la divergenza non era osservabile
da nessuna suite.

**How to apply:** quando tocchi il DTO di una notifica, verifica lo stesso nome di campo in *tutti*
i moduli della catena e nel modello TypeScript del Client UI, e tieni un test di serializzazione che
fallisca se il nome cambia.

## Regola 2 — `@Value` senza `${...}` non è un errore, è una stringa letterale

L'adapter dell'engine puntava a un host inesistente perché l'annotazione conteneva il nome della
proprietà senza la sintassi di interpolazione. Spring non segnala nulla: inietta il testo così com'è.
Il sintomo è un errore di rete su un URL dal nome sospetto, non un errore di configurazione.

**How to apply:** davanti a un URL inter-servizio che "non esiste", controlla per prima cosa la
sintassi dell'annotazione prima di indagare rete, DNS o porte.

## Regola 3 — non passare segreti come parametri dei metodi dei controller

In zoon-core un aspect di logging serializza **tutti** gli argomenti di **ogni** metodo dei
controller e li scrive a livello INFO. Un header sensibile ricevuto come parametro del controller
finisce quindi in chiaro nei log a ogni chiamata.

**How to apply:** leggi gli header sensibili dalla richiesta corrente (o in un filtro/interceptor),
mai come parametro del metodo del controller.

## Regola 4 — un inoltro che restituisce sempre "vero" nasconde i guasti

Il passaggio core→user-manager restituiva un esito positivo fisso: qualunque rifiuto a valle
(destinatario di un'altra organizzazione, mittente inesistente) risultava un successo per il
chiamante. Un inoltro deve propagare l'errore, non normalizzarlo.

## Nota operativa sulla verifica manuale

Per provare la catena a mano bastano infrastruttura, user-manager e core; **zoon-configurator deve
essere avviato**, perché core recupera da lì la configurazione usata nelle chiamate B2B e senza di
esso ogni chiamata fallisce con un 500 che sembra un bug applicativo.
