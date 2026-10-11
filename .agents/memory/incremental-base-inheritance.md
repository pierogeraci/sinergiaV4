---
name: Cambio incrementale del tipo base
description: Decisioni sulla preservazione di campi e configurazioni durante il cambio della base.
---

Il cambio della base di un'entità esistente è additivo: conservare anche i campi
ereditati dalla base precedente e le copie piatte legacy già presenti.
Non usare il cambio base come occasione per bonificare duplicati o dati degli item.

**Why:** il requisito esclude cancellazioni e bonifiche senza una strategia concordata;
i campi precedentemente ereditati possono già avere personalizzazioni e valori salvati.

**How to apply:** aggiungere i campi mancanti dalla base corrente; i figli annidati
restano autorevoli. Con ID, tipo o appartenenza diversi sullo stesso nome, bloccare
esplicitamente l'operazione prima delle scritture invece di indovinare quale definizione
debba prevalere, anche se gli ID appartengono a versioni dello stesso campo.

Layout, permessi e policy locali vanno conservati, non sostituiti con quelli della nuova
base. I nuovi campi richiedono configurazione esplicita nel layout e nei permessi.

**Why:** importare autorizzazioni dalla base può concedere accessi involontari; rimpiazzare
layout locali cancellerebbe personalizzazioni non correlate al cambio base.

**How to apply:** distinguere l'eredità dei campi dall'eredità di configurazioni
autorizzative; non introdurre concessioni automatiche per rendere visibile un nuovo campo.

`defaultLayoutId` null nella richiesta di update significa «Nessuno», non «invariato»: il PUT è completo e
l'Admin rimanda sempre il valore. Nei test di cambio base la richiesta deve inviare il layout già associato.
**Why:** un test del 9/10 pretendeva il ripristino silenzioso, in conflitto con la regola successiva del layout.
