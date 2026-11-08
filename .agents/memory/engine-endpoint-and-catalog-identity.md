---
name: Destinazione engine e identità dei cataloghi
description: Motivazioni della configurazione per ambiente e dell'indipendenza delle preferenze dai profili SQL
---

La topologia engine è configurazione esplicita dell'ambiente, non un'impostazione
dell'organizzazione. Non reintrodurre fallback automatici verso URL del database.

**Why:** il seed della nuova installazione reinseriva il backend legacy anche dopo
correzioni manuali. L'utente ha approvato una soluzione completa, non il solo cambio porta.

**How to apply:** preservare HTTPS e validare la destinazione; correggere insieme
installer e configurazione in uso. Business Central può legittimamente usare 8081.

Cataloghi e preferenze Client devono usare il profilo engine verificato, senza
dipendere dalla presenza dello specchio SQL. Le preferenze legacy non vanno
riassegnate automaticamente. I tab non più visibili restano configurati, ma nascosti.

**Why:** i profili effettivi del Client possono non esistere in PostgreSQL; i fallback
per organizzazione danno identità sbagliate, non semplicemente risultati incompleti.

**How to apply:** separare definizioni app per organizzazione/ruolo dalle preferenze
per tenant/profilo; derivare ruolo e gruppo dai record engine, non dagli header.
Verificare anche cambio app, default e salvataggio dei tab, non soltanto la lista.

Anche lo storico personale deve usare l'identità engine; non assumere che il
profilo numerico SQL esista. Conservare i log legacy senza attribuzione automatica.

**Why:** una lettura autenticata inviava `"null"` come filtro numerico e falliva;
le nuove registrazioni devono poter essere attribuite allo stesso profilo usato
dalla lettura, non diventare righe anonime impossibili da ritrovare.

**How to apply:** verificare insieme scrittura, lettura e archiviazione dello
storico; non correggere il 500 restituendo semplicemente una pagina vuota.

La UI attuale viene compilata e servita staticamente dal workflow infrastructure.
Un controllo TypeScript non aggiorna ciò che il browser riceve.

**Why:** un test browser del pulsante Riprova vedeva ancora il bundle precedente
nonostante la modifica sorgente e il controllo statico passassero.

**How to apply:** ricostruire la UI prima dei test browser; distinguere lo spinner
globale dai caricamenti dei singoli widget, che hanno classi CSS identiche.