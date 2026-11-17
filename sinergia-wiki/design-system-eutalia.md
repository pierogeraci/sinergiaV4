# Design system Eutalia Documentale

Estratto dal mock-up «Documentale Eutalia» (`artifacts/mockup-sandbox/src/components/mockups/eutalia-documentale/`: `home.css`, `login.css`, `Home.tsx`, `Login.tsx`). Descrive ciò che il mock-up usa già; nessuna schermata è stata modificata.

## Principi
- Interfaccia amministrativa densa, chiara, con testi piccoli (10-13 px) e molta struttura (schede, tabelle, tab).
- Il blu istituzionale guida azioni e stato attivo; l'oro è solo un accento (preferiti, bordi decorativi, stato «salvato»).
- Etichette di sezione e intestazioni di tabella in maiuscolo, grassetto, con spaziatura aumentata.

## Token

### Colori
| Token | Valore | Uso |
|---|---|---|
| `blue` | `#005aa9` | Azione primaria, tab/nav attivo, link, focus |
| `blue-d` | `#003f77` | Hover primario, testo tab attivo |
| `blue-l` | `#e8f1fa` | Sfondo hover icone, badge contatore attivo, voce selezionata |
| `navy` | `#002f87` | Titoli, marchio |
| `gold` | `#c99700` | Accento (preferiti, decorazioni) |
| `bg` | `#f4f7fa` | Sfondo pagina |
| `surface` | `#ffffff` | Schede, header, popup |
| `line` | `#e5e7eb` | Bordi di schede e separatori |
| `line-2` | `#d1d5db` | Bordi di campi e pulsanti |
| `tx` | `#1f2937` | Testo principale |
| `tx2` | `#6b7280` | Testo secondario, intestazioni |
| `green` / `green-l` | `#15803d` / `#effaf2` | Stato positivo (completato) |
| `saved` | testo `#a16f00`, sfondo `#fff8e2`, bordo `#ebcf83` | Stato «salvato» |
| `th-bg` | `#f8fafc` | Intestazione tabella e hover di riga di navigazione |
| `badge-bg` / `badge-tx` | `#edf1f5` / `#66717e` | Contatori nei tab |

### Tipografia
- Famiglia: Inter (400, 500, 600, 700, 800), con fallback `'Segoe UI', system-ui, sans-serif`.
- Base 13 px, interlinea 1.45.
- Scala usata: 9, 10, 11, 12, 13, 14, 15, 18, 19 px. Titoli di pagina 18-19 px/800; titolo scheda 11 px/800 maiuscolo con `letter-spacing: .045em`; intestazioni tabella 10 px/800 maiuscolo con `.035em`; corpo tabella 11 px.

### Forma e spazio
- Raggi: 3, 5, 6 (pulsanti, campi), 7, 8 (schede), 9 (badge), 10 (popup).
- Altezze: header 58 px; pulsante 34 px (piccolo 27 px); riga di tab 43 px; intestazione tabella 38 px; campo del popup 36 px.
- Padding schede 13-16 px; gap tipici 6, 10, 12, 16, 24 px.
- Ombra solo sul popup: `0 24px 80px #16233440`; sfondo oscurato `#1825366e`.
- Focus: contorno 2 px `blue`, offset 2 px.

## Componenti
- **Header**: bianco, 58 px, bordo inferiore `line`, sticky. Logo a sinistra, navigazione principale (Home, Ricerca) con sottolineatura 3 px blu sull'attiva, icone e utente a destra.
- **Pulsante** `.dh-btn`: bianco, bordo `line-2`, raggio 6, 12 px/700; hover bordo e testo blu. Varianti: `--primary` (blu pieno, testo bianco), `--small`, `--saved`.
- **Scheda** `.dh-card`: bordo `line`, raggio 8, sfondo bianco; intestazione con icona grigio-azzurra (`#9fb1bf`) e titolo maiuscolo.
- **Tab** `.dh-tabs`: 12 px/700, sottolineatura 3 px blu sull'attivo; contatore in pillola (`badge-bg`, blu chiaro se attivo).
- **Tabella** `.dh-table`: intestazione `th-bg` maiuscola, celle 11 px, link in blu 700, filtri per colonna sotto l'intestazione, colonna azioni con icone da 36 px.
- **Badge entità**: pillole colorate per entità (testo scuro su sfondo tenue della stessa tinta).
- **Popup** `.dh-modal`: larghezza max 540 px, raggio 10, intestazione con titolo 16-18 px navy e X, corpo con etichette 11 px/700 `tx2`, azioni a destra (Annulla, Continua primario).
- **Login**: due colonne (46%/54%): pannello illustrato a sinistra con titolo navy e punti elenco con bullet oro; modulo a destra con pulsante blu pieno.

## Pagina del record (mock-up, aggiunta dopo la prima estrazione)
Componenti nuovi, classi `.eu-*` in `documentale.css`: intestazione del record (simbolo 31 px, titolo, pillole di stato, metadati separati da barre), barra «Successivo» con contatore, tab (Anteprima, Dettaglio, Documenti e collegamenti, Storia), tabella chiave/valore dei dati del file, anteprima della prima pagina, schede «Azioni sul file», pulsanti Modifica / Salva modifiche / Annulla.

**Incoerenza da risolvere:** questa pagina usa una palette e caratteri diversi dalla Home e dal Login: blu `#075ca8` (dark `#06467f`, pale `#eaf2fa`), navy `#152f50`, testo `#263548`, DM Sans per il testo e Manrope per i titoli, base 12 px. I token sopra (Inter, blu `#005aa9`) restano quelli di riferimento perché sono già usati dal Client; nel Client la pagina del record è stata realizzata con questi token (vedi sotto).

## Applicazione al Client
Nel Client Angular i token sono ora variabili CSS globali `--eu-*` in `src/assets/scss/_custom.scss` (`blue`, `blue-d`, `blue-l`, `navy`, `line`, `line-2`, `tx`, `tx2`). Le usa il pulsante «Nuovo» con il suo popup (`sinergia-new-entity-button`). Le altre schermate del Client mantengono i loro stili: vanno migrate gradualmente alle variabili.

## Pagina del record nel Client (`/item/<id>`)
Implementata nel solo front-end `sinergia-client-ui-doc` (nessun servizio Java modificato), con i token `--eu-*` del Client (palette e caratteri della Home, non quelli divergenti del mock-up).

- **Barra risultati**: «Torna all'elenco», posizione «n di N · elenco», Precedente/Successivo. Il contesto è la pagina dell'elenco da cui si è aperto il record (righe ordinate, filtrate e paginate), salvato in sessionStorage; senza contesto (deep link) si vede solo il ritorno. In modifica il cambio record è disabilitato.
- **Intestazione**: simbolo, titolo, pillole (entità, stato workflow, condiviso), preferito, metadati (assegnatari, storia dell'istanza, ultimo aggiornamento), tag. Azioni: eventuale azione personalizzata in evidenza, menu «Azioni» (modifica, copia collegamento `item-details/<entità>/<id>`, preferiti, tag, collaboratori, note, altre azioni configurate), Modifica / Annulla / Salva modifiche.
- **Lettura e modifica**: un record esistente si apre in lettura, uno nuovo in modifica. In lettura il form riceve una copia dei dati senza permessi di scrittura (restano tag, note e allegati del record); i permessi completi restano nei dati del record usati dalle azioni, e il server resta comunque il controllo finale. Annulla scarta le modifiche; un Salva riuscito riporta in lettura. Il cambio di tab non scarta le modifiche.
- **Tab**: Anteprima (solo se l'entità contiene asset), Dettagli, Documenti e collegamenti (con il numero di documenti), Storia.
- **Anteprima**: PDF nel visore del browser con navigazione di pagina propria (totale letto dal nodo `/Pages` del file, indicativo) o immagine; metadati dell'entità asset (proprietà di audit vuote nascoste) e dati del file; azioni Scarica, Stampa, «Versioni e anteprima completa». Senza documenti mostra lo stato vuoto a tutta larghezza; senza permessi di visibilità sull'entità asset, il messaggio dedicato.
- **Campi data/ora**: il selettore applica lo stato abilitato/disabilitato ai controlli del form (l'attributo `disabled` non ha effetto con i reactive form); prima di questa correzione la parte data restava modificabile anche su campi in sola lettura.

## Piano di allineamento al mock-up e stato (8 novembre 2026)
Complessità: **Bassa** = solo front-end, componenti già esistenti; **Media** = front-end esteso o integrazione con API esistenti; **Alta** = modifiche ai servizi Java o regole di autorizzazione.

| # | Passo | Complessità | Stato |
|---|---|---|---|
| 1 | Layout generale, header, token `--eu-*` | Bassa | Fatto |
| 2 | Home: Recenti, Workflow (con «Assegnato a»), Preferiti | Bassa | Fatto |
| 3 | Pagina record: intestazione, pillole, Precedente/Successivo | Media | Fatto |
| 4 | Anteprima documento principale | Bassa | Fatto |
| 5 | Dettagli in lettura/modifica | Media | Fatto |
| 6 | Documenti e collegamenti | Alta | Fatto |
| 7 | Storia | Media | Fatto |
| 8 | Preferiti (stella in lista e nel record, card Home) | Bassa | Fatto |
| 9 | Tag: dialog con ricerca, creazione con Invio, chip nell'intestazione | Media | Fatto |
| 10 | Note e allegati: pannello laterale con contatore, upload, nuova nota | Media | Fatto |
| 11 | Workflow e assegnati: «Assegnatario» / «Altri assegnatari» nel record, colonna nella Home | Alta | Fatto |
| 12 | Condividi con altri: scelta profili, permesso lettura/modifica, elenco e rimozione | Alta | Fatto |
| 13 | Collaudo con un secondo utente reale | Media | Da fare |

### Condivisione (engine)
- Le condivisioni sono in `data.collaborators` dell'item e sono gestite solo dal server (endpoint `/ws-impl/collaborator`): un salvataggio generico le conserva.
- `read` = sola visibilità; `modify` = campi scrivibili e salvataggio, mai le transizioni di workflow. Una voce per profilo; non si condivide con se stessi; `modify` solo se chi condivide può salvare.
- Profili condivisibili: engine `/collaborator/profiles` → entity → core → BFF `/clients/users/profiles/items/collaborators/profiles/`.
- `workflowAssignee` e `workflowPotentialOwners` sono calcolati in lettura dall'engine e non vengono salvati.
