---
name: Loghi per installazione (UI Documentale)
description: come si impostano i loghi per cliente senza che gli aggiornamenti li cancellino, e perche' non stanno in release/ui
---
- Loghi per installazione: file in `/opt/sinergia-NOME/branding/` (fuori da `release/`), percorsi nelle chiavi `LOGO_LOGIN` / `LOGO_HEADER` di `environment.json` della UI Documentale.
- Riserve: chiave assente = logo EUTALIA della build; file mancante/nome errato = `LogoSinergia.svg`.
- **Why:** l'aggiornamento sostituisce l'intera `release/ui` e conserva solo `environment.json`; un file messo a mano in `assets/images` sparisce. L'utente ha scelto la cartella esterna dopo aver valutato le alternative, e ha chiesto il logo Sinergia come riserva per file errati.
- Trappola: `angular.json` della Documentale ignora `**/sinergia-logo*` negli asset: un file con quel nome non arriva nella dist (404). Usare `LogoSinergia.svg`.
- **How to apply:** nuove personalizzazioni per cliente (altri loghi, immagini) vanno nella cartella `branding` + chiavi in `environment.json`, mai in `release/ui`.
