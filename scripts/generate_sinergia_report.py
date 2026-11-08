#!/usr/bin/env python3
"""Generate the Sinergi@PA Admin/Client analysis as a self-contained DOCX.

The project deliberately does not depend on python-docx.  This small generator
uses the OOXML parts directly so it can run in the existing Maven/Angular
workspace without changing the build.
"""
from __future__ import annotations

import html
import os
import re
import zipfile
from pathlib import Path
from xml.sax.saxutils import escape

OUT = Path("deliverables/Analisi_SinergiPA_Admin_Client.docx")
TMP = Path("/tmp/sinergia-report")
TMP.mkdir(parents=True, exist_ok=True)
OUT.parent.mkdir(parents=True, exist_ok=True)

NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
RNS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
PKG = "http://schemas.openxmlformats.org/package/2006/relationships"

def x(s: str) -> str:
    return escape(str(s), {'"': '&quot;', "'": '&apos;'})

def p(text="", style=None, bold=False, italic=False, code=False, color=None):
    props = ""
    if style: props += f'<w:pStyle w:val="{style}"/>'
    runprops = ""
    if bold: runprops += "<w:b/>"
    if italic: runprops += "<w:i/>"
    if code: runprops += '<w:rFonts w:ascii="Consolas" w:hAnsi="Consolas"/>'
    if color: runprops += f'<w:color w:val="{color}"/>'
    rp = f"<w:rPr>{runprops}</w:rPr>" if runprops else ""
    # preserve line breaks in code and diagram blocks
    chunks = str(text).split("\n")
    runs = []
    for i, c in enumerate(chunks):
        if i: runs.append("<w:br/>")
        runs.append(f"<w:r>{rp}<w:t xml:space=\"preserve\">{x(c)}</w:t></w:r>")
    return f"<w:p>{props}{''.join(runs)}</w:p>"

def page_break():
    return '<w:p><w:r><w:br w:type="page"/></w:r></w:p>'

def table(rows, widths=None, header=True, font=17):
    if not rows: return ""
    cols = max(len(r) for r in rows)
    if widths is None: widths = [900] * cols
    grid = "".join(f'<w:gridCol w:w="{w}"/>' for w in widths)
    out = [f'<w:tbl><w:tblPr><w:tblBorders><w:top w:val="single" w:sz="4" w:color="B7C9D6"/><w:left w:val="single" w:sz="4" w:color="B7C9D6"/><w:bottom w:val="single" w:sz="4" w:color="B7C9D6"/><w:right w:val="single" w:sz="4" w:color="B7C9D6"/><w:insideH w:val="single" w:sz="4" w:color="D9E3EA"/><w:insideV w:val="single" w:sz="4" w:color="D9E3EA"/></w:tblBorders></w:tblPr><w:tblGrid>{grid}</w:tblGrid>']
    for ri, row in enumerate(rows):
        cells = []
        for ci in range(cols):
            val = row[ci] if ci < len(row) else ""
            if isinstance(val, (list, tuple)):
                cellp = "".join(p(v, bold=(ri == 0 and header), code=False) for v in val)
            else:
                cellp = p(val, bold=(ri == 0 and header))
            shade = '<w:shd w:fill="DCEAF2"/>' if ri == 0 and header else ""
            cells.append(f'<w:tc><w:tcPr><w:tcW w:w="{widths[ci]}" w:type="dxa"/>{shade}</w:tcPr>{cellp}</w:tc>')
        out.append(f'<w:tr>{"".join(cells)}</w:tr>')
    out.append("</w:tbl>")
    return "".join(out)

def code_block(text):
    return table([[text]], [900], header=False)

def svg(name, title, nodes):
    """Create a compact BPMN-like SVG: events, tasks, gateways and flows."""
    w = max(900, 190 * len(nodes))
    parts = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="180" viewBox="0 0 {w} 180">',
             '<style>text{font-family:Arial;font-size:14px;fill:#17324d}.task{fill:#dceaf2;stroke:#2d6587;stroke-width:2}.event{fill:#fff;stroke:#1d7b52;stroke-width:3}.gateway{fill:#fff4c2;stroke:#a97a00;stroke-width:2}.flow{stroke:#4c6375;stroke-width:2;marker-end:url(#a)}</style>',
             '<defs><marker id="a" markerWidth="8" markerHeight="8" refX="7" refY="4" orient="auto"><path d="M0,0 L8,4 L0,8 z" fill="#4c6375"/></marker></defs>']
    for i, (kind, label) in enumerate(nodes):
        cx = 80 + i * 180
        if i < len(nodes)-1:
            parts.append(f'<line class="flow" x1="{cx+45}" y1="90" x2="{cx+135}" y2="90"/>')
        if kind == "event":
            parts.append(f'<circle class="event" cx="{cx}" cy="90" r="28"/>')
        elif kind == "gateway":
            parts.append(f'<path class="gateway" d="M{cx},58 L{cx+32},90 L{cx},122 L{cx-32},90 Z"/>')
        else:
            parts.append(f'<rect class="task" x="{cx-52}" y="62" rx="8" width="104" height="56"/>')
        words = label.split(" ")
        for j in range(0, len(words), 2):
            parts.append(f'<text x="{cx}" y="{140+j*8}" text-anchor="middle">{" ".join(words[j:j+2])}</text>')
    parts.append(f'<text x="12" y="22" font-weight="bold">{x(title)}</text></svg>')
    path = TMP / f"{name}.svg"
    path.write_text("".join(parts), encoding="utf-8")
    return path

DIAGRAMS = [
    svg("approvazione", "BPMN 2.0 — Approvazione anagrafica", [("event","Start"),("task","Inserisci / aggiorna"),("task","Controllo qualità"),("gateway","Valida?"),("task","Approva"),("event","End")]),
    svg("protocollo", "BPMN 2.0 — Protocollazione e smistamento", [("event","Ricezione"),("task","Registra protocollo"),("task","Classifica"),("task","Smista UO"),("gateway","SLA?"),("event","End")]),
    svg("fascicolo", "BPMN 2.0 — Fascicolazione", [("event","Documento"),("task","Proponi fascicolo"),("gateway","Conforme?"),("task","Eredita metadati"),("task","Conferma archivista"),("event","End")]),
    svg("firma", "BPMN 2.0 — Firma (integrazione esterna)", [("event","Richiesta"),("task","Prepara pacchetto"),("task","Provider firma"),("gateway","Esito?"),("task","Aggiorna stato"),("event","End")]),
    svg("conservazione", "BPMN 2.0 — Versamento e scarto", [("event","Chiusura"),("task","Prepara SIP"),("task","Conservatore"),("gateway","Accettato?"),("task","Conserva / scarta"),("event","End")]),
]

evidence = [
    ("E1", "Admin entità", "zoon-admin-ui/.../widget-entity-form.component.ts", "Form per nome, etichette, parent, ricerca, regole, layout, workflow, permessi, azioni, job e flag zoonDoc/creatable."),
    ("E2", "Admin proprietà", "zoon-admin-ui/.../widget-property-form.component.ts", "Tipi, widget, valori da stringa/regola, riferimenti ad altre entità, ricerca, ordinamento, colonne, validatore e listener."),
    ("E3", "Admin workflow", "zoon-admin-ui/.../widget-workflow-form.component.ts", "Seleziona container/processo jBPM, visualizza diagramma e nodi, associa policy ai nodi."),
    ("E4", "Admin automazioni", "widget-actions-form.component.ts; widget-job-form.component.ts", "Azioni SALVA/ELIMINA/custom con regole e script; job con azioni e permessi."),
    ("E5", "Admin sicurezza", "widget-permissions-form.component.ts; organization-chart/components/*", "CRUD per componenti; utenti, gruppi, ruoli applicativi e profili operativi."),
    ("E6", "Engine entità", "zoon-engine/.../domain/service/ZoonEntityService.java", "CRUD, versioni, stati, ricerca e componenti per entità; relazioni a workflow/layout/policy/action/job/permission."),
    ("E7", "Engine workflow", "zoon-engine/.../domain/service/ZoonWorkflowService.java; infrastructure/workflow/JbpmWorkflowEngine.java", "Container/processi/nodi, start/signal, assegnazione e task tramite KIE/jBPM."),
    ("E8", "Engine regole", "infrastructure/codengine/JaninoCodeEngine.java; domain/service/RuleService.java", "Compilazione Janino: classe con metodo run(Map), con ZOON_SDK e RULE_LOGGER nei parametri."),
    ("E9", "Engine item", "zoon-engine/.../domain/service/ItemService.java", "Creazione, aggiornamento, ricerca paginata e ciclo di vita delle istanze Mongo."),
    ("E10", "Note/allegati", "domain/service/NoteAndAttachmentService.java; zoon-widget-note; zoon-asset-document", "Note collegate, allegati e upload di asset; GridFS lato backend."),
    ("E11", "Client operativo", "zoon-widget-entity; zoon-widget-advanced-search; zoon-widget-todo-list; zoon-widget-notifications", "Form dinamici, ricerca avanzata, task/notifiche e navigazione delle istanze."),
    ("E12", "Template", "zoon-configurator/.../TemplateCatalogServiceImpl.java", "Catalogo template e allegati con stato attivo; non dimostra da solo generazione DOCX/PDF."),
    ("E13", "Comunicazioni", "communicator/src; replit.md", "Microservizio di comunicazione presente, ma non evidenza sufficiente per PEC o canali certificati."),
]

requirements = [
("R-01","Organigramma","1.1–1.8","Admin","Definire AOO, uffici/gruppi, responsabili, mezzi e servizi/specializzazioni.","Coperto","E5; componenti organization-chart e gruppi gerarchici.","P1","Evidenza di base; AOO/servizio condiviso richiedono verifica."),
("R-02","Anagrafiche","2.1–2.3","Admin + Client","Gestire PA, persona fisica/giuridica, stati e ciclo di vita.","Parzialmente coperto","E5 per utenti; E1/E2 per entità custom; non emerge un catalogo anagrafico tipizzato completo.","P1","R-01, integrazione IPA opzionale."),
("R-03","Anagrafiche","2.4–2.6","Trasversale","Approvazione, qualità, estemporanei, import/export e merge duplicati.","Parzialmente coperto","E7 può orchestrare approvazione; E8 validazioni; merge/AI/import governati non risultano esposti come modulo.","P1","R-02; API/import e audit."),
("R-04","Anagrafiche","2.7–2.10","Admin + Client","IPA, rubriche, deduplica e versionamento attributi.","Non coperto","Nessuna evidenza repository di connettore IPA o servizio merge/versioning anagrafico.","P2","R-03; provider IPA e algoritmo deduplica."),
("R-05","Archivio","3","Admin","Istituire archivi con perimetro, diritti, versionamento e tracciamento.","Parzialmente coperto","E1/E5/E6 consentono entità e ACL; archivio come contenitore configurabile e versionato non è evidenziato.","P1","R-01, modello archivio."),
("R-06","Entità Dati","4.1–4.3.1","Admin","Definire tipi/istanze e dati identificativi.","Coperto","E1, E2, E6, E9; entityName, label, parent, searchable, zoonDoc e creatable.","P1","R-05 per legame archivistico."),
("R-07","Entità Dati","4.3.1–4.3.4","Admin","Attributi tipizzati, riferimenti e blocchi AGID.","Parzialmente coperto","E2 supporta tipi e weak reference; blocco AGID protocollazione va modellato/configurato, non risulta predefinito.","P1","R-06; definizione metadati."),
("R-08","Entità Dati","4.3.5–4.3.11","Admin + Client","Regole, visibilità, diritti, specializzazioni, riservatezza e scarto.","Parzialmente coperto","E8 e E5 coprono regole/ACL; visibilità contestuale, specializzazioni e scarto normativo richiedono estensione.","P1","R-06, R-01."),
("R-09","Entità Dati","3.4–3.7","Admin + Client","Template, ciclo di vita, versioning e relazioni.","Parzialmente coperto","E12 catalogo template; E6/E9 versioni entità/item; generazione e policy di conservazione non provate.","P2","R-07, integrazione documentale."),
("R-10","Ruoli/Mansioni","4.1–4.6","Admin","Permessi CRUD, diritti applicativi e profilo operativo.","Parzialmente coperto","E5 gestisce utenti/gruppi/ruoli/profili e permission component-based; mansione/contesto completo va verificato.","P1","R-01, R-05."),
("R-11","Classificazione","5.1–5.6","Admin + Client","Titolario, metadati, fascicolazione e classificazione difforme.","Non coperto","Non emerge un modulo Admin dedicato al titolario o API di classificazione nel perimetro esaminato.","P1","R-05/R-07; modello e UI."),
("R-12","Aggregazioni","6.1–6.6","Admin + Client","Serie, fascicoli, sottofascicoli, metadati ed eredità.","Non coperto","Relazioni custom sono possibili via E2, ma non un ciclo archivistico dedicato né eredità automatica.","P1","R-11; modello archivistico."),
("R-13","Workflow","7.1–7.3","Admin + Client","Processi event-driven, task utente e service task.","Parzialmente coperto","E3/E7 coprono processi jBPM deployati, nodi, policy e task; event bus/service task di dominio richiedono verifica.","P1","R-06, jBPM/KIE."),
("R-14","Workflow","7.4–7.7","Client + Trasversale","Notifiche real-time, SLA, escalation e legame alle entità.","Parzialmente coperto","E11 notifiche/task; E7 task; non provati timer SLA/escalation configurabili e correlazione completa.","P1","R-13, communicator."),
("R-15","Firma","8.1–8.8","Client + Trasversale","Firma PAdES/CAdES/XAdES, profili, modelli e audit.","Non coperto","Nessun provider/SDK/firma qualificata individuato; E9/E10 sono prerequisiti documentali.","P1","R-09, provider qualificato."),
("R-16","Comunicazioni","9.1–9.4","Admin + Client","Canali in ingresso/uscita, messaggi e notifiche.","Parzialmente coperto","E13 communicator; E11 notifiche. Canali e routing specifici da verificare.","P1","R-14; configurazione provider."),
("R-17","Comunicazioni","9.5–9.8","Admin + Client","PEC, segnatura, rubriche e workflow comunicazione.","Non coperto","Nessuna evidenza di connettore PEC o segnatura conforme nel codice esaminato.","P1","R-15/R-16; provider PEC."),
("R-18","Conservazione","10.1–10.7","Trasversale","SIP, versamento, esiti, conservatore e massimario di scarto.","Non coperto","Non risultano API, job o adapter per conservatore accreditato né processo di scarto.","P1","R-09, R-12, conservatore."),
("R-19","Template","11.1–11.3","Admin + Client","Catalogo, template multiformato e generazione documento.","Parzialmente coperto","E12 catalogo e allegati; motore Mustache/Handlebars e generazione DOCX/PDF non attestati.","P2","R-09; motore documentale."),
("R-20","Template","11.4–11.6","Admin + Client","Segnatura, versioni pubblicate e integrazione con protocollo.","Parzialmente coperto","E12 supporta attivo/versione a catalogo; segnatura/protocollo non coperti.","P2","R-17, R-19."),
("R-21","Specializzazioni","12.1–12.3","Admin","Catalogo servizi, uffici erogatori e patrimonio per servizio.","Non coperto","Nessun modello/controller/UI specializzazioni individuato nel repository esaminato.","P2","R-01, R-08."),
("R-22","Specializzazioni","12.4–12.8","Admin + Client","Tagging automatico, trasferimento/condivisione, reporting e SLA.","Non coperto","Richiede nuove entità, regole cross-entity, migrazione relazioni e dashboard; non confondere con E8/E11.","P2","R-21, R-13/R-14."),
]

def module_section(title, req_ids, overview, admin, client, model, steps, rules, security, jobs, diagram=None):
    chunks = [p(title, "Heading1"), p(overview), p("Valutazione Admin", "Heading2"), p(admin),
              p("Esperienza Client e configurazione sottostante", "Heading2"), p(client),
              p("Modello dati proposto", "Heading2"), p(model),
              p("Passaggi Admin ordinati", "Heading2")]
    for i,s in enumerate(steps,1): chunks.append(p(f"{i}. {s}"))
    chunks += [p("Regole e codice proposto", "Heading2")]
    for rule in rules:
        if len(rule) != 4:
            raise ValueError(f"Regola malformata in {title}: {rule!r}")
        name, desc, code, status = rule
        chunks += [p(f"{name} — {status}", "Heading3"), p(desc), code_block(code)]
    chunks += [p("Workflow / processo", "Heading2")]
    if diagram:
        chunks.append(p(f"Diagramma BPMN 2.0: {diagram.name}", italic=True))
        chunks.append(f"__IMAGE__:{diagram}")
    chunks.append(p("Nodi e comportamento: Start/evento di ingresso; user task assegnato al profilo/UO; service task solo se esiste un adapter; gateway per esito/validità; timer SLA ed escalation sono marcati come estensione; error end per rollback/audit; end per stato concluso."))
    chunks += [p("Ruoli, permessi e diritti", "Heading2"), p(security),
               p("Azioni e job", "Heading2"), p(jobs)]
    chunks.append(p("Requisiti correlati", "Heading2"))
    chunks.append(p(" / ".join(req_ids)))
    return chunks

body = []
body += [p("Analisi requisiti Sinergi@PA — Admin e Client", "Title"),
         p("Roadmap concreta per il monorepo Zoon | Documento di analisi e specifica operativa", italic=True),
         p("Versione 1.0 — 20 agosto 2026"),
         p("Obiettivo", "Heading1"),
         p("Trasformare il documento funzionale Moduli_Principali_della_Piattaforma_Sinergi@PA in una roadmap verificabile per la piattaforma esistente. La valutazione non considera coperto un requisito solo perché descritto nella fonte: richiede evidenza di codice, UI o servizio nel repository."),
         p("Come leggere il documento", "Heading1"),
         table([["Etichetta","Significato"],["Admin","Configurazione, governo, sicurezza o manutenzione eseguita dall’interfaccia amministrativa."],["Client","Fruizione operativa: ricerca, form, task, notifiche, note, allegati e azioni."],["Trasversale","Contratto comune tra Admin, Client, engine e integrazioni."],["Coperto","Evidenza concreta sufficiente nel repository per lo scope indicato."],["Parzialmente coperto","Esiste una parte riusabile, ma mancano capability o flussi espliciti."],["Non coperto","Non è stata trovata implementazione sufficiente; serve sviluppo o provider."],["Da verificare","Indizio presente ma non dimostrabile senza test/inventario runtime."],["P1/P2/P3","Priorità: prerequisito o rischio alto / valore importante / miglioramento successivo."]],[1900,7000]),
         p("Metodo e limiti", "Heading1"),
         p("Sono state lette la fonte DOCX completa (sezioni 1–12, conclusioni e glossario), replit.md e i componenti Admin/Client e servizi indicati nel piano. Le citazioni di repository sono sintetiche e puntano a percorsi reali; l’ellissi indica il prefisso noto del modulo, non un file inventato. I task ancora proposti non sono conteggiati come funzionalità già presenti."),
         p("Indice", "Heading1"),
         p("Il campo seguente è un indice Word aggiornabile: in Word selezionare l’indice e premere F9 se non viene calcolato automaticamente."),
         '<w:p><w:fldSimple w:instr="TOC \\o &quot;1-3&quot; \\h \\z \\u"><w:r><w:t>Indice (aggiornare con F9)</w:t></w:r></w:fldSimple></w:p>',
         page_break(),
         p("1. Sintesi decisionale", "Heading1"),
         p("La piattaforma è già un framework configurabile per entità, attributi, regole, workflow jBPM, azioni, job, permessi e organigramma. È quindi adatta a una prima verticalizzazione Sinergi@PA attraverso configurazione Admin. Non è però corretto presentarla già come sistema completo di protocollo, fascicolazione, firma qualificata, PEC e conservazione: questi domini richiedono modelli dedicati, audit normativo e integrazioni esterne."),
         table([["Area","Oggi riusabile","Gap principale","Decisione"],["Modellazione","Entità/proprietà/riferimenti/versioni","Archivio, titolario, fascicoli e specializzazioni","Avviare con configurazione e spike archivistico."],["Processi","jBPM/KIE, nodi, policy, task","SLA/escalation e service task di dominio","Definire contratti BPMN e adapter."],["Sicurezza","Utenti, gruppi, ruoli, profili, CRUD componenti","Profilo operativo completo e riservatezza archivistica","Formalizzare matrice UO/mansione/diritto."],["Operatività","Form dinamici, ricerca, note, asset, notifiche","Protocollazione, firma, PEC, conservazione","Separare MVP interno da integrazioni certificate."]],[1900,2300,3200,1500]),
         p("2. Evidenze del repository", "Heading1"),
         table([["ID","Componente","Percorso / riferimento","Evidenza verificata"], *evidence],[650,1800,2800,3000]),
         p("Interpretazione delle evidenze", "Heading2"),
         p("E1–E5 dimostrano la superficie di configurazione Admin; E6–E10 dimostrano i servizi core/engine e la persistenza; E11–E13 dimostrano la fruizione Client e alcuni servizi di supporto. L’assenza di una voce nell’elenco non è prova assoluta di assenza nel monorepo, ma è una lacuna da chiudere con inventario/test prima di stimare."),
         page_break(),
         p("3. Matrice riepilogativa dei requisiti", "Heading1"),
         p("La fonte contiene descrizioni, esempi SQL/graph e capacità aspirazionali. Sono state normalizzate in 22 requisiti tracciabili, mantenendo modulo e sezione di origine e accorpando solo duplicazioni concettuali."),
         table([["ID","Modulo","Fonte/sezione","Classe","Requisito","Copertura Admin","Evidenza / gap","Priorità","Dipendenze"], *requirements],[500,1050,900,800,1900,1100,2200,550,800]),
         page_break(),
         p("4. Matrice delle entità e classificazione semplice/documentale", "Heading1"),
         p("Regola progettuale: un’anagrafica o una configurazione è semplice; un’entità è documentale solo quando ha contenuto/file, ciclo di vita archivistico, versioning del contenuto o requisiti di firma/conservazione. Un riferimento a un documento non trasforma automaticamente il riferito in documentale."),
          table([["Entità proposta","Tipo","Attributi essenziali","Relazioni/cardinalità","Configurazione / sviluppo"],
              ["AOO / Ufficio / Gruppo / Profilo","semplice","codice, denominazione, stato, parent, profilo, mansione","Gruppo 0..N figli; profilo N..N utenti; ufficio 1..N servizi","Gruppi/profili esistono; AOO/mansione formale da estendere/verificare."],
              ["Soggetto / Persona / PA","semplice","tipo, codice fiscale/IPA, denominazione, recapiti, stato, validità","Soggetto 1..N recapiti; entità N..N soggetti","Entità custom e riferimenti configurabili; catalogo e deduplica da sviluppare."],
              ["Archivio","semplice","codice, AOO, visibilità, piano, stato, version, responsabile","AOO 1..N archivi; archivio 1..N entità","Nuovo modello e UI Admin."],
              ["Documento","documentale","numero, data, oggetto, autore, ufficio, classificazione, riservatezza, stato","Documento N..1 entità; N..N allegati; N..1 fascicolo","zoonDoc + item/allegati coprono base; archivio/firma/conservazione mancanti."],
              ["Allegato / Asset","documentale","nome, mime, hash, versione, contenuto, metadati","Documento 1..N asset","E10 e GridFS; integrazione firma/conservazione da aggiungere."],
              ["Titolario / Voce / Fascicolo","semplice + documentale","codice, descrizione, validità, responsabile, stato","Voce 1..N figli; fascicolo N..1 voce; documento N..N fascicoli","Nuovo modulo archivistico; riferimento custom non basta per eredità."],
              ["Workflow / Task","semplice + stato operativo","processo, nodo, assegnatario, stato, SLA, esito","Entità 1..N workflow; workflow 1..N task","E3/E7 coprono jBPM; SLA/escalation/contesto richiedono estensione."],
              ["Specializzazione / Servizio","semplice","codice, nome, stato, descrizione, uffici erogatori","Servizio N..N uffici/documenti/task","Nuovo modello, tagging cross-entity e reporting."],
              ["Template","semplice + asset documentale","nome, lingua, versione, stato, formato, allegato","Template N..N entità; versione 1..N allegati","E12 catalogo; rendering e segnatura da integrare."],
         ],[1600,1100,2300,2600,2100]),
         page_break()]

body += module_section("5. Organigramma, AOO e profilo operativo", ["R-01","R-10"],
    "La fonte considera il profilo operativo (ufficio/gruppo + mansione) il contesto di ogni operazione.",
    "Copertura parziale: Admin espone utenti, gruppi, ruoli applicativi e profili; i gruppi sono gerarchici e i profili assegnabili agli utenti. Non è stata dimostrata una configurazione completa di AOO, mezzi di trasmissione, mansioni e servizio condiviso.",
    "Nel Client l’utente dovrebbe selezionare un profilo al login e cambiare contesto senza perdere il lavoro corrente. Il modello minimo configurabile oggi è utente → profilo → ruolo/permessi; il contesto AOO/UO va aggiunto al token/sessione e all’audit.",
    "Usare IGroup/IProfile/IUser e le relazioni esistenti come base. Aggiungere, se approvato, AOO(code,name,status), OrganizationalUnit(parentId), JobRole(code), OperationalProfile(user,unit,jobRole,validFrom,validTo). Cardinalità: utente 1..N profili; profilo 1..1 UO e mansione; UO 0..1 parent.",
    ["Creare la gerarchia gruppi e le unità organizzative.",
     "Creare ruoli applicativi e profili con ambito UO/mansione.",
     "Associare utenti ai profili e impostare defaultProfile.",
     "Configurare permission per componenti leggibili/scrivibili/creabili/eliminabili.",
     "Eseguire test di cambio profilo e audit: se il contesto non è presente, negare operazioni sensibili."],
    [("Validazione contesto","All’accesso a un’azione verificare profilo attivo e validità temporale.","class CtxRequired { public Object run(java.util.Map p) { if (p.get(\"activeProfileId\") == null) return false; return true; } }","Proposta Janino verificabile; richiede che activeProfileId sia inserito nei parameters.")],
    "Admin: amministratore AOO può CRUD su configurazione; responsabile UO gestisce membri autorizzati; operatore non modifica ACL. Client: il profilo attivo limita lettura/scrittura e deve comparire nell’audit.",
    "Azione utente CAMBIA_PROFILO (nuova se il Client non la espone). Job giornaliero di verifica profili scaduti: read-only, idempotente, logga anomalie; nessuna cancellazione automatica.",
    None)

body += module_section("6. Anagrafiche e qualità del dato", ["R-02","R-03","R-04"],
    "La fonte descrive soggetti PA, persone e imprese, approvazione, unicità, recapiti, import/export, IPA, rubriche, merge e AI.",
    "Parziale: le entità custom e le regole di validazione sono riusabili; utenti e profili sono amministrabili. Non c’è evidenza sufficiente di un master data management anagrafico, connettore IPA, merge governato o AI.",
    "Il Client deve proporre soggetti durante la compilazione, mostrare stato bozza/in approvazione/attivo e impedire duplicati evidenti. La ricerca avanzata esistente può essere il punto di consultazione, non sostituisce un servizio di deduplicazione.",
    "Soggetto semplice: tipo, codiceUnivoco, denominazione, stato, validFrom/To. ContactPoint semplice 0..N. Documento anagrafico allegato documentale 0..N. Entità di dominio riferisce 0..N soggetti con ruolo (mittente, destinatario, contraente).",
    ["Definire l’entità Soggetto e i valori tipizzati.",
     "Impostare searchable/sortable/tableColumn sui campi di lookup.",
     "Creare regola di unicità per codice e validatore sui recapiti.",
     "Associare workflow di approvazione e policy di modifica.",
     "Solo dopo un adapter certificato attivare sincronizzazione IPA; mantenere sourceSystem e lastSync."],
    [("Codice univoco","Blocco su codice fiscale/IPA duplicato.","class ValidateSubject { public Object run(java.util.Map p) { Object code=p.get(\"codiceUnivoco\"); return code != null && !code.toString().isBlank(); } }","Janino: la query di unicità richiede una nuova API SDK, quindi lo snippet è solo validazione locale."),
     ("Normalizzazione","Prima del salvataggio trim e uppercase del codice.","class NormalizeSubject { public Object run(java.util.Map p) { Object v=p.get(\"codiceUnivoco\"); return v == null ? null : v.toString().trim().toUpperCase(); } }","Compatibile come calcolo; mapping del valore restituito al campo richiede contratto della rule action.")],
    "Ruoli: Data Steward CRUD anagrafiche; Responsabile approva; Operatore può usare soggetti approvati ma non alterare codice univoco. Diritto applicativo IMPORT_ANAGRAFICA e MERGE_ANAGRAFICA non devono essere simulati con un semplice CRUD.",
    "Azione MERGE_ANAGRAFICA e import massivo richiedono endpoint, anteprima, conflitti e audit. Job IPA (eventuale): frequenza concordata, cursor/checkpoint, retry con backoff, idempotenza su sourceSystem+externalId; provider esterno obbligatorio.",
    DIAGRAMS[0])

body += module_section("7. Archivio ed Entità Dati", ["R-05","R-06","R-07","R-08","R-09"],
    "È l’area con il miglior fit rispetto al prodotto: entità, proprietà e istanze sono il nucleo già implementato.",
    "E1/E2/E6/E9 dimostrano copertura concreta per modello, attributi tipizzati, riferimenti, ricerca, stati e item. Archivio, titolario, riservatezza normativa, blocchi AGID e scarto non sono da dichiarare coperti.",
    "Il Client renderizza form dinamici e ricerca secondo la configurazione Admin. Entità semplice: configurazione/anagrafica senza file o processo archivistico. Entità documentale: zoonDoc=true o modello con asset/versione/firma/conservazione; la marcatura va esplicitata e testata.",
     "Entità semplici di supporto (AOO, UO, Soggetto, VoceTitolario), Documento e Allegato. Per ogni proprietà: type/widget, validator/listener, searchable/sortable/tableColumn e weak reference. Documento zoonDoc=true con asset/versione; Allegato documentale con hash e contenuto.",
     ["Creare prima entità semplici di supporto (AOO, UO, Soggetto, VoceTitolario), poi Documento e Allegato. Per ogni proprietà impostare type/widget, validator/listener, searchable/sortable/tableColumn e weak reference. Pubblicare solo dopo test della versione draft."],
    [("Titolo obbligatorio","Blocca un Documento senza titolo.","class ValidateTitle { public Object run(java.util.Map p) { Object v=p.get(\"title\"); return v != null && !v.toString().trim().isEmpty(); } }","Pattern Janino certo: classe con run(Map); il tipo di regola va associato a validationRuleId."),
     ("Eredità metadati","Se un fascicolo è presente, proporre classificazione e ufficio dal fascicolo.","class InheritMetadata { public Object run(java.util.Map p) { return p.get(\"parentMetadata\"); } }","Pseudocodice dichiarato: serve API SDK per leggere/scrivere metadati collegati e gestione conflitti."),
     ("Visibilità riservata","Negare accesso quando il profilo non è tra gli autorizzati.","class SecurityRule { public Object run(java.util.Map p) { return Boolean.TRUE.equals(p.get(\"profileAllowed\")); } }","Validazione del parametro; alimentazione profileAllowed e filtro query richiedono estensione se non già nel contesto.")],
    "Admin: Entity Administrator CRUD sul modello; Security Administrator gestisce policy; Archivista configura classificazione/scarto (nuovo diritto). Client: Crea/Modifica/Leggi/Elimina sono permessi distinti per componente, non equivalgono a firma o conservazione.",
    "Azioni configurabili oggi: SALVA, ELIMINA, custom con ruleId e script pre/post/hiding/disabled; job legati a entity con action/permission. Per job archivistici servono trigger, lock distribuito, retry e audit, da implementare prima.",
    None)

body += module_section("8. Classificazione, aggregazioni e patrimonio documentale", ["R-11","R-12"],
    "Titolario, fascicoli, serie, sottofascicoli ed eredità sono il principale gap del modello archivistico.",
    "Non coperto come modulo dedicato. Un weak reference può rappresentare un collegamento, ma non gestisce validità del piano, classificazione difforme, chiusura fascicolo o eredità atomica.",
    "Il Client deve offrire lookup di voce/fascicolo, proposta automatica e conferma archivista; un documento diventa documentale per contenuto e responsabilità di conservazione, mentre voce e serie restano semplici configurazioni.",
    "Titolario semplice gerarchico; Fascicolo documentale-logico con stato OPEN/CLOSED; Serie semplice con regole di aggregazione; Documento documentale. Documento N..N classificazioni solo se la policy lo consente; Fascicolo 1..N documenti.",
    ["Approvare il piano con versioni e date di efficacia.",
     "Creare voci con parent, codice, descrizione, responsabile e stato.",
     "Creare fascicoli con classificazione obbligatoria e stato.",
     "Aggiungere riferimenti Documento→Fascicolo e Documento→Voce.",
     "Implementare prima di tutto la policy di chiusura e la prova di eredità; non usare una regola isolata come conservazione."],
    [("Classificazione obbligatoria","Per Documento documentale, fascicolo o voce obbligatoria prima della pubblicazione.","class RequireClass { public Object run(java.util.Map p) { return p.get(\"classificazioneId\") != null; } }","Validazione Janino compatibile; controllo di efficacia temporale del titolario richiede SDK/query."),
     ("Eredità con conflitto","Se il documento ha valori diversi dal fascicolo, sospendere e chiedere conferma.","class MetadataConflict { public Object run(java.util.Map p) { return Boolean.TRUE.equals(p.get(\"conflict\")) ? \"REVIEW\" : \"OK\"; } }","Proposta: il workflow deve interpretare REVIEW; non è un’API già accertata.")],
    "Archivista: CRUD piano/fascicoli e conferma; Operatore: proposta e lettura; Responsabile: chiusura. Diritto CLASSIFY e CLOSE_FOLDER separati da WRITE_DOCUMENT. Riservatezza ereditata solo con policy esplicita e audit.",
    "Azione PROPONI_FASCICOLO (nuova se non presente). Job di controllo fascicoli in scadenza settimanale; idempotenza su fascicolo+data; escalation al responsabile. Scarto e conservazione restano fuori fino all’integrazione.",
    DIAGRAMS[2])

body += module_section("9. Workflow e task management", ["R-13","R-14"],
    "jBPM/KIE è presente e l’Admin associa container/processo/nodi/policy. La fonte richiede anche event-driven, SLA, escalation e notifiche real-time.",
    "Parziale: E3/E7 sono evidenze forti per processo deployato, nodi, assegnazione e signal. Il catalogo Admin non è un editor BPMN; importa processi già disponibili nel container. Timer SLA, escalation e service task di dominio richiedono verifica e adapter.",
    "Il Client deve mostrare task assegnati, in corso, completati, scadenze, esiti ed errori, consentendo start/complete/signal solo con il profilo autorizzato. La configurazione sottostante è workflow + node policy + action/permission + eventuali job.",
    "Workflow semplice con process/container/jbpmId; Task stato operativo con assignee/profileId, dueAt, SLA, outcome; Documento/entità 1..N istanze. Il task di jBPM è la fonte runtime; la proiezione applicativa deve conservare correlazione e idempotencyKey.",
    ["Deployare il BPMN in KIE e verificare container/process version.",
     "Creare workflow Admin selezionando container e processo.",
     "Caricare nodi e associare policy/etichette multilingua.",
     "Definire input/output e correlazione entity/item.",
     "Testare assegnazione, start, complete, errore e riapertura; solo dopo aggiungere timer."],
    [("SLA","Quando dueAt è superato, restituire stato IN_SCADENZA/SCADUTO.","class SlaState { public Object run(java.util.Map p) { long now=(Long)p.get(\"now\"); long due=(Long)p.get(\"dueAt\"); return now>due ? \"OVERDUE\" : \"ACTIVE\"; } }","Snippet Janino dimostrativo: tipi e valori devono essere concordati con il payload reale."),
     ("Assegnazione","Consentire il completamento solo al profilo assegnato o delegato.","class CanComplete { public Object run(java.util.Map p) { return Boolean.TRUE.equals(p.get(\"assigneeAllowed\")); } }","Compatibile come guard; delega e query task richiedono contratti runtime.")],
    "Admin: Workflow Administrator configura processo/policy; Process Owner definisce SLA; Security Administrator governa policy. Client: Task Worker esegue; Supervisor riassegna/escalation con diritto separato. Ogni transizione deve produrre audit.",
    "Job di polling/recovery task sospesi (se necessario): ogni minuto, lock e correlation id, retry limitato, nessuna duplicazione. Job escalation: ogni 15 min, invia notifica tramite communicator, idempotente su task+finestra SLA. La frequenza è proposta, non configurazione già attestata.",
    DIAGRAMS[1])

body += module_section("10. Firma digitale, comunicazioni e PEC", ["R-15","R-16","R-17"],
    "La fonte richiede firma qualificata, profili e modelli, canali in/out, PEC, segnatura e integrazione workflow.",
    "E13 dimostra un microservizio communicator, ma non un connettore PEC o firma qualificata. E10 gestisce asset, utile come prerequisito, non come firma. Valutazione: firma/PEC non coperte; notifiche generiche parzialmente coperte.",
    "Il Client deve mostrare documento da firmare, stato PENDING/SIGNED/REJECTED, destinatari e ricevute. La configurazione Admin deve descrivere provider, certificati, mapping e policy; mai memorizzare segreti nel modello entità.",
    "Documento e asset documentali semplici da un punto di vista dati, ma il contenuto firmato e la ricevuta PEC sono documentali con hash, formato, timestamp, providerId, esito e chain di audit. Relazione Documento 1..N SignatureRequest e Communication.",
    ["Definire il contratto astratto SignatureProvider e PecProvider.",
     "Definire mapping documento/versione → payload esterno e callback.",
     "Configurare workflow con service task isolato e compensazione.",
     "Salvare solo metadati, hash, esito e riferimento sicuro al provider.",
     "Eseguire test con sandbox del provider; validare firme e ricevute con componente qualificato."],
    [("Pre-firma","Bloccare se asset mancante o hash non calcolabile.","class CanSign { public Object run(java.util.Map p) { return Boolean.TRUE.equals(p.get(\"assetReady\")) && Boolean.TRUE.equals(p.get(\"hashReady\")); } }","Guard Janino; calcolo hash, firma e validazione sono API esterne."),
     ("PEC esito","Mappare delivery/acceptance/reject a stato workflow.","class PecOutcome { public Object run(java.util.Map p) { return p.get(\"providerStatus\"); } }","Solo mapping proposto: serve adapter e contratto eventi.")],
    "Diritto SIGN_DOCUMENT distinto da WRITE_DOCUMENT; diritto SEND_PEC distinto da CREATE_COMMUNICATION. Responsabile firma e operatore non sono intercambiabili. Audit obbligatorio di richiesta, provider, esito e timestamp.",
    "Job retry provider: backoff esponenziale, massimo N tentativi da definire, idempotencyKey documento+versione+tipo. Job ricevute PEC: webhook preferibile; polling solo come fallback. Nessun provider viene attivato nell’ambito di questa analisi.",
    DIAGRAMS[3])

body += module_section("11. Conservazione sostitutiva e scarto", ["R-18"],
    "La conservazione richiede SIP, versamento, pacchetti, esiti, conservatore accreditato e massimario.",
    "Non coperto. Asset/GridFS e versioni item sono storage applicativo, non conservazione a norma. Servono responsabile, metadati, pacchetti, esiti firmati e retention.",
    "Il Client deve mostrare stato di versamento e ricevute senza consentire cancellazioni arbitrarie. L’Admin configura policy e mapping, ma il versamento deve essere un’integrazione certificata.",
    "SIP/AIP e ricevuta sono documentali immutabili; policy di conservazione semplice versionata; fascicolo/documento documentali. Cardinalità documento 0..N versamenti, ciascuno con esito e packageId; scarto solo dopo autorizzazione e retention.",
    ["Definire metadati minimi e massimario con responsabile.",
     "Implementare un adapter Conservatore con endpoint, autenticazione via secrets e callback.",
     "Generare SIP deterministico e hashato.",
     "Persistire esito, ricevuta e correlazione senza sostituire l’originale.",
     "Implementare scarto come workflow autorizzato, con doppia conferma e audit."],
    [("Pronto al versamento","Verificare chiusura, classificazione, hash e firma se richiesta.","class ReadyForPreservation { public Object run(java.util.Map p) { return Boolean.TRUE.equals(p.get(\"closed\")) && Boolean.TRUE.equals(p.get(\"metadataComplete\")); } }","Guard configurabile; conformità del SIP richiede adapter e test normativo.")],
    "Archivista prepara; Responsabile conservazione autorizza; operatore non elimina. Diritto PRESERVE e DISPOSE separati. Ogni job deve essere idempotente su documentVersion+packageType.",
    "Job nightly per pacchetti pronti, con lock e retry; job di polling esiti o webhook; job di scarto solo dopo workflow completato. Frequenze proposte e non attive senza provider.",
    DIAGRAMS[4])

body += module_section("12. Template e modelli", ["R-19","R-20"],
    "Il catalogo template è presente nel configurator, mentre la fonte richiede rendering DOCX/PDF/HTML, segnatura e versioni pubblicate.",
    "Parziale: E12 dimostra catalogo, lingua, nome, active e allegati. Non è prova di motore Mustache/Handlebars, placeholder risolti, PDF o segnatura.",
    "Il Client seleziona template pubblicato, visualizza anteprima e genera una nuova versione di documento. Template semplice/configurazione; output generato documentale.",
    "Template(name,language,format,status,version,attachmentId); TemplateBinding entità→template; GeneratedDocument documentale con sourceTemplateVersion e inputHash. Una sola versione pubblicata per chiave nome+lingua+formato.",
    ["Creare catalogo e allegare il modello.",
     "Definire placeholder consentiti e whitelist di fonti dati.",
     "Pubblicare una versione dopo validazione.",
     "Invocare motore di rendering tramite servizio isolato.",
     "Salvare output come asset con hash e correlazione al template."],
    [("Placeholder obbligatori","Fallire in modo esplicito se mancano dati richiesti.","class RequiredTemplateData { public Object run(java.util.Map p) { return Boolean.TRUE.equals(p.get(\"allPlaceholdersResolved\")); } }","Guard Janino; parser e rendering non sono dimostrati nel repository.")],
    "Template Administrator CRUD catalogo; operatore usa solo pubblicati; GeneratedDocument si modifica creando nuova versione. Diritto PUBLISH_TEMPLATE separato da WRITE_TEMPLATE.",
    "Job di validazione catalogo settimanale; job di cleanup solo dopo retention e mai su output documentali senza policy. Generazione su richiesta deve avere idempotencyKey.",
    None)

body += module_section("13. Specializzazioni e servizi erogati", ["R-21","R-22"],
    "La fonte propone il servizio come asse organizzativo per tagging, condivisione tra uffici, trasferimenti e reporting.",
    "Non coperto: non è presente un modello specializzazione/servizio, né UI Admin o regole cross-entity con dashboard. Non riutilizzare il semplice tag come se garantisse trasferimento e audit.",
    "Il Client dovrebbe filtrare patrimonio e task per servizio, mostrando ufficio produttore e uffici erogatori. Sottostante: Specializzazione semplice; collegamenti a Documento/Task/Fascicolo come relazioni governate.",
    "Specializzazione(code,name,description,status); ServiceOffice(serviceId,officeId,validFrom,validTo); DocumentService(documentId,serviceId,sourceOfficeId); TaskService. Cardinalità servizio N..N uffici e N..N documenti/task. Trasferimento chiude la relazione precedente e apre quella nuova, senza spostare fisicamente documenti.",
    ["Definire catalogo servizi e uffici erogatori.",
     "Creare proprietà/riferimenti solo dopo il modello relazionale.",
     "Implementare regole di tagging come estensione cross-entity.",
     "Implementare vista/reporting e trasferimento con anteprima.",
     "Aggiungere audit e rollback logico del trasferimento."],
    [("Tag gara","Se entità, ufficio, CIG e soglia coincidono, proporre servizio.","class TagService { public Object run(java.util.Map p) { return Boolean.TRUE.equals(p.get(\"isDetermina\")) && Boolean.TRUE.equals(p.get(\"cigPresent\")) ? \"GARE-PUB\" : null; } }","Proposta verificabile; lookup ufficio/soglia e scrittura relazioni richiedono nuova API SDK."),
     ("Servizio e visibilità","Consentire accesso se profilo appartiene a un ufficio erogatore valido.","class ServiceVisibility { public Object run(java.util.Map p) { return Boolean.TRUE.equals(p.get(\"officeIsProvider\")); } }","Guard; filtro query cross-collection e trasferimento non presenti.")],
    "Service Owner configura; UO erogatrice opera; Security Administrator concede condivisione; Auditor legge report. Diritto TRANSFER_SERVICE e SHARE_SERVICE separati da CRUD documento.",
    "Job di ricostruzione tagging: solo dopo API, batch con dry-run e idempotenza su documento+servizio+regola. Reporting on-demand o cache; non dichiarare dashboard coperta da semplici query.",
    None)

body += [page_break(), p("14. Specifica trasversale: regole, azioni e job", "Heading1"),
         p("Le regole già accertate usano JaninoCodeEngine: il codice viene compilato con SimpleCompiler, caricato per nome classe e invocato sul metodo run(Map). Il motore inserisce nei parametri ZOON_SDK e RULE_LOGGER. Questo consente validazioni/calcoli/guard, non autorizza a inventare API SDK per query cross-entity, firma o conservazione."),
         table([["Capacità","Configurabile oggi","Richiede estensione"],["Validazione booleana/calcolo locale","Sì: regola Java/Janino con run(Map), associata alla configurazione supportata.","Contratto stabile dei parametri e test di compilazione."],["Visibilità/disabled/hiding azione","Campi presenti in Admin e interpretati dal Client tramite Function.","Sicurezza server-side deve replicare il controllo; non affidarsi al JavaScript Client."],["CRUD componenti","Sì: permission readable/writable/addable/removable.","Diritti applicativi e profilo operativo contestuale."],["Workflow jBPM","Sì: container/processo/nodi/policy.","SLA, escalation, service task di dominio, recovery."],["Job","Sì: associazione job ad azioni/permessi.","Scheduler/trigger, lock, retry e idempotenza per dominio."],["Firma/PEC/conservazione","No.","Adapter, contratti, provider e audit normativo."]],[1900,3400,3000]),
         p("Regola minima per ogni snippet", "Heading2"),
         p("Ogni snippet deve avere nome classe unico, metodo pubblico run(Map), parametri documentati e test di compilazione. I riferimenti p.get(\"...\") sono contratti da definire: dove la piattaforma non espone un parametro o una API, il testo lo marca come proposta/pseudocodice e non come funzione disponibile."),
         p("Azioni", "Heading2"),
         p("Usare SALVA per il percorso built-in già previsto; ELIMINA e custom richiedono ruleId secondo il form Admin. Pre/post script, hidingCondition e disabledCondition sono codice Client: vanno trattati come UX, mai come enforcement di sicurezza. Per azioni nuove (MERGE, TRANSFER_SERVICE, PRESERVE, DISPOSE) servono endpoint backend, audit e permission dedicati."),
         p("Job", "Heading2"),
         p("Ogni job proposto deve specificare trigger/frequenza, destinatari, retry, lock e chiave di idempotenza. Un job non deve cancellare dati per default. Le frequenze nel presente documento sono esempi di progettazione e diventano operative solo dopo implementazione e approvazione."),
         p("15. Sicurezza e audit", "Heading1"),
         p("Separare quattro piani: (1) accesso Admin alla configurazione; (2) permesso CRUD sul componente; (3) diritto applicativo sensibile (firma, invio, trasferimento, scarto); (4) visibilità derivata dal profilo operativo, UO, archivio e livello di riservatezza. Il Client non può essere la sola sede del controllo."),
         table([["Ruolo/profilo","Admin","Client"],["Platform Administrator","CRUD modelli tecnici, regole, layout","Nessuna operatività documentale implicita"],["Security Administrator","Utenti, gruppi, ruoli, policy, permessi","Audit e consultazione autorizzata"],["Archivista / Responsabile conservazione","Piano, fascicoli, retention, versamento/scarto","Conferma classificazione, chiusura, conservazione"],["Responsabile UO / Service Owner","Profili, assegnazioni e servizi nel proprio perimetro","Approva, riassegna, condivide se autorizzato"],["Operatore / Task Worker","Nessuna configurazione","Crea, modifica, completa task secondo policy"],["Auditor","Sola lettura configurazione e log","Sola lettura patrimonio/log autorizzati"]],[2200,3000,3100]),
         p("Audit minimo", "Heading2"),
         p("Timestamp, utente, profilo operativo, UO, operazione, risorsa/versione, esito, correlationId, sourceSystem e motivazione per negazioni. Per provider esterni: requestId, hash payload, stato, retry e ricevuta. Le operazioni distruttive devono essere soft-delete o workflow autorizzato fino a definizione normativa."),
         p("16. Roadmap prioritaria e prerequisiti", "Heading1"),
         table([["Fase","Obiettivo","Prerequisiti","Output / criterio di accettazione"],["0 — baseline","Inventario runtime e test di copertura Admin/Client","Ambienti jBPM/KIE, Mongo, PostgreSQL, profili di test","Mappa endpoint, test CRUD, workflow di prova e lista gap confermata."],["1 — modello fondativo P1","AOO/UO/profili, Soggetto, Archivio, Documento, Allegato","Decisione sul tenant/contesto, nomenclatura e diritti","Entità pubblicabili, relazioni validate, audit e permessi server-side."],["2 — archivio P1","Titolario, fascicolo, classificazione, workflow approvazione/smistamento","Modello fase 1; BPMN approvati","Caso documento→fascicolo completato con eredità e conflitto gestiti."],["3 — task e comunicazioni","SLA, escalation, notifiche, communicator","Contratto task/correlation/idempotenza","Task scaduto notificato una volta e visibile nel Client."],["4 — integrazioni P1","Firma, PEC, conservazione","Scelta provider, sandbox, requisiti legali e sicurezza segreti","Test end-to-end con ricevute e audit; nessun provider simulato in produzione."],["5 — valore P2","Template rendering, specializzazioni, reporting, AI/deduplica","API cross-entity, motore documentale, governance dati","Dry-run, metriche, rollback e dashboard; stime solo dopo spike."]],[1200,2100,2500,2900]),
         p("Rischi e decisioni da prendere", "Heading2"),
         p("Rischio principale: confondere configurabilità di un campo o di un link con la disponibilità di un dominio completo. Prima di stimare: confermare versioning e retention; decidere dove vive il profilo operativo; definire l’event model tra engine/communicator; scegliere provider PEC/firma/conservazione; stabilire se l’AI è ammessa e con quali dati; definire audit e segregazione dei compiti."),
         page_break(),
         p("17. Catalogo delle fonti", "Heading1"),
         p("Fonte funzionale primaria: attached_assets/Moduli_Principali_della_Piattaforma_Sinergi@PA__1787240394949.docx, documento v2.0, sezioni 1–12, conclusioni e glossario."),
         table([["Modulo","Sezioni normalizzate"],["Organigramma","1.1–1.8: AOO, amministratori, uffici/gruppi, mezzi, specializzazioni."],["Anagrafiche","2.1–2.13: soggetti, stati, qualità, AI, IPA, rubriche, merge, versioning."],["Archivio","3: contenitore logico, visibilità, diritti, tracciamento e versionamento."],["Entità Dati","4.1–4.3.11, 3.4–3.7: modello, attributi, regole, visibilità, template, ciclo vita, versioni."],["Ruoli e Mansioni","4.1–4.6: permessi, diritti, profilo operativo."],["Classificazione","5.1–5.6: titolario, metadati, fascicolazione, difformità."],["Aggregazioni","6.1–6.6: serie, fascicoli, eredità."],["Workflow","7.1–7.7: task, notifiche, SLA, integrazione entità."],["Firma","8.1–8.8: modalità, formati, profili, audit."],["Comunicazioni","9.1–9.8: canali, PEC, segnatura, rubriche."],["Conservazione","10.1–10.7: SIP, conservatore, scarto."],["Template","11.1–11.6: catalogo, generazione, segnatura, versioni."],["Specializzazioni","12.1–12.8: servizi, tagging, trasferimento, reporting."]],[1900,6800]),
         p("18. Appendice — diagrammi e criteri di verifica", "Heading1"),
         p("I diagrammi inseriti nelle sezioni operative sono rappresentazioni leggibili del flusso BPMN 2.0 richiesto. Non sono file BPMN eseguibili: il deployment jBPM richiede XML BPMN 2.0 validato, mapping di input/output, policy, attori e adapter. Per l’approvazione tecnica usare i nodi descritti accanto a ciascun diagramma e verificare start/user/service task, gateway, timer, error/end e audit."),
         p("Checklist di accettazione", "Heading2"),
         p("☐ Ogni requisito ha ID, fonte, classe, priorità e dipendenze.\n☐ Ogni giudizio Admin cita evidenza o gap e livello implicito di confidenza.\n☐ Le entità sono marcate semplice/documentale con motivazione.\n☐ Regole Janino sono proposte e i parametri/API non accertati sono dichiarati.\n☐ Workflow distinguono ciò che è jBPM già disponibile da timer/adapter mancanti.\n☐ PEC, IPA, firma, conservazione, AI/fuzzy e SMS/provider esterni non sono dichiarati coperti.\n☐ Roadmap e prerequisiti separano configurazione, sviluppo e integrazione."),
         p("Conclusione", "Heading1"),
         p("Il percorso consigliato è una verticalizzazione incrementale: partire dal framework configurabile già presente, formalizzare il modello archivistico e il profilo operativo, poi introdurre integrazioni certificate con contratti e audit. Questa sequenza riduce il rischio di costruire configurazioni apparentemente complete ma non conformi o non eseguibili dal Client/engine."),
]

# Convert image markers to relationships and DrawingML.
image_entries = []
def image_xml(path: Path, idx: int) -> str:
    image_entries.append(path)
    rid = f"rIdImg{idx}"
    # SVG is supported by current Word versions and keeps diagrams sharp.
    return f'''<w:p><w:r><w:drawing><wp:inline xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" distT="0" distB="0" distL="0" distR="0"><wp:extent cx="8200000" cy="1640000"/><wp:docPr id="{idx}" name="{x(path.stem)}"/><a:graphic xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:nvPicPr><pic:cNvPr id="{idx}" name="{x(path.name)}"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed="{rid}" xmlns:r="{RNS}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="8200000" cy="1640000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>'''

rendered = []
for item in body:
    if isinstance(item, str) and item.startswith("__IMAGE__:"):
        rendered.append(image_xml(Path(item.split(":",1)[1]), len(image_entries)+1))
    else:
        rendered.append(item)

styles = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="{NS}">
<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/><w:rPr><w:sz w:val="20"/><w:szCs w:val="20"/><w:color w:val="243B53"/><w:fonts w:ascii="Aptos" w:hAnsi="Aptos"/></w:rPr><w:pPr><w:spacing w:after="120" w:line="276" w:lineRule="auto"/></w:pPr></w:style>
<w:style w:type="paragraph" w:styleId="Title"><w:name w:val="Title"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="38"/><w:color w:val="0B4F71"/></w:rPr><w:pPr><w:spacing w:after="260"/></w:pPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/><w:rPr><w:b/><w:sz w:val="28"/><w:color w:val="0B4F71"/></w:rPr><w:pPr><w:outlineLvl w:val="0"/><w:keepNext/><w:spacing w:before="300" w:after="140"/></w:pPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="23"/><w:color w:val="1D6B8C"/></w:rPr><w:pPr><w:outlineLvl w:val="1"/><w:keepNext/></w:pPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading3"><w:name w:val="heading 3"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="21"/><w:color w:val="557A95"/></w:rPr><w:pPr><w:outlineLvl w:val="2"/><w:keepNext/></w:pPr></w:style>
</w:styles>'''

sect = f'<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="900" w:right="850" w:bottom="900" w:left="850"/><w:headerReference w:type="default" r:id="rIdHeader"/><w:footerReference w:type="default" r:id="rIdFooter"/><w:pgNumType w:fmt="decimal"/></w:sectPr>'
document = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="{NS}" xmlns:r="{RNS}" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"><w:body>{''.join(rendered)}{sect}</w:body></w:document>'''

header = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:hdr xmlns:w="{NS}"><w:p><w:pPr><w:jc w:val="right"/></w:pPr><w:r><w:rPr><w:color w:val="557A95"/><w:sz w:val="16"/></w:rPr><w:t>Sinergi@PA — analisi Admin e Client</w:t></w:r></w:p></w:hdr>'''
footer = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:ftr xmlns:w="{NS}"><w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:rPr><w:color w:val="557A95"/><w:sz w:val="16"/></w:rPr><w:t>Documento di analisi | </w:t></w:r><w:fldSimple w:instr="PAGE"><w:r><w:t>1</w:t></w:r></w:fldSimple></w:p></w:ftr>'''

content_types = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Default Extension="svg" ContentType="image/svg+xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/><Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/><Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/><Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/><Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/><Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/></Types>'''
rels = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="{PKG}"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/><Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/></Relationships>'''
doc_rels = ['<?xml version="1.0" encoding="UTF-8" standalone="yes"?>', f'<Relationships xmlns="{PKG}"><Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/><Relationship Id="rIdHeader" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/><Relationship Id="rIdFooter" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>']
for i, path in enumerate(image_entries, 1):
    doc_rels.append(f'<Relationship Id="rIdImg{i}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/{path.name}"/>')
doc_rels.append("</Relationships>")
core = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?><cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Analisi requisiti Sinergi@PA — Admin e Client</dc:title><dc:subject>Roadmap funzionale e tecnica</dc:subject><dc:creator>Replit Agent</dc:creator><dc:language>it-IT</dc:language></cp:coreProperties>'''
app = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties"><Application>Replit Agent</Application></Properties>'

with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("[Content_Types].xml", content_types)
    z.writestr("_rels/.rels", rels)
    z.writestr("word/document.xml", document)
    z.writestr("word/styles.xml", styles)
    z.writestr("word/header1.xml", header)
    z.writestr("word/footer1.xml", footer)
    z.writestr("word/_rels/document.xml.rels", "".join(doc_rels))
    z.writestr("docProps/core.xml", core)
    z.writestr("docProps/app.xml", app)
    for path in image_entries:
        z.write(path, "word/media/" + path.name)
print(f"created {OUT} ({OUT.stat().st_size} bytes, {len(rendered)} blocks, {len(image_entries)} diagrams)")