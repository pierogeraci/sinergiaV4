---
name: APP_ID e stili dei componenti Angular
description: Un APP_ID contenente caratteri non validi in CSS fa scartare al browser tutti i fogli di stile dei componenti con incapsulamento emulato.
---

# APP_ID non normalizzato = stili dei componenti silenziosamente inattivi

Il valore fornito per `APP_ID` finisce dentro i nomi degli attributi che Angular
genera per l'incapsulamento emulato (`_ngcontent-<APP_ID>-cNNN`,
`_nghost-<APP_ID>-cNNN`). Se contiene caratteri non ammessi in un identificatore
CSS — tipicamente il `.` e il `:` di un "host:porta" o di un dominio — il
selettore di attributo risulta invalido e **il browser scarta l'intera regola**.
Il risultato: ogni componente con `ViewEncapsulation.Emulated` (il default) gira
senza il proprio foglio di stile, in tutte le pagine e in tutti gli ambienti.

**Regola:** un `APP_ID` calcolato a runtime va sempre normalizzato a
`[A-Za-z0-9_-]`.

**Why:** un difetto di layout (un pannello che non scorreva) è stato inseguito
per iterazioni aggiungendo regole CSS sempre più specifiche. Le regole erano
correttamente presenti nel bundle servito, ma non venivano mai applicate. Solo
la misura diretta nel browser ha mostrato `display`/`overflow` ai valori di
default e zero regole corrispondenti in `document.styleSheets`.

**How to apply:**
- Sintomo tipico: la regola esiste nel bundle ma lo stile calcolato non cambia,
  mentre funzionano gli stili globali e quelli dei componenti con
  `ViewEncapsulation.None`. Prima di aggiungere altro CSS, contare le regole che
  corrispondono davvero: se il tag `<style>` del componente esiste ma
  `sheet.cssRules.length` è quasi zero, il problema è il selettore, non la regola.
- Attenzione all'impatto: correggere l'`APP_ID` **riattiva in un colpo solo**
  gli stili di tutti i componenti, che potrebbero essere rimasti inerti a lungo.
  Verificare visivamente le schermate principali dopo il fix.
