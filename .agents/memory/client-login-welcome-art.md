---
name: Immagini welcome del Client UI
description: La login Client deve mostrare l'illustrazione di sfondo e la scritta sovrapposta richieste dall'utente.
---

Nella login del Client UI la sezione welcome deve usare l'immagine
`sinergia-welcome.jpg` come sfondo con `cover`, senza ripetizione, altezza
minima pari alla viewport e posizione `center bottom`. La scritta sovrapposta
deve essere `assets/images/sinergia-welcome-title.png` a larghezza piena e
altezza automatica.

**Why:** l'utente ha richiesto esplicitamente queste due immagini, al posto
del gradiente e del wordmark che comparivano nella login.

**How to apply:** quando si modifica la login o la configurazione delle build,
controllare che entrambi i file siano pubblicati e visibili anche dopo la
compilazione; non basta che siano presenti nei sorgenti.

Il logo predefinito del Client deve usare `LogoSinergia.svg` sia
nell'intestazione sia nella login e nelle schermate di recupero/cambio
password, con il percorso definito nel CSS e non direttamente nell'HTML.

**Why:** l'utente ha richiesto questo asset e il percorso nel CSS, poi ha
ribadito che il vecchio wordmark restava visibile nell'intestazione:
modificare soltanto il form di login non copre il componente selezionato.

**How to apply:** controllare anche il logo predefinito dell'intestazione,
non solo quello del form. Preservare gli eventuali loghi personalizzati
dell'organizzazione; non confondere il marchio con la scritta welcome.