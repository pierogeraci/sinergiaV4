---
name: API di configurazione e versionamento
description: Aggiunta di permessi e job a entità pubblicate e rischio di aggiornamenti parziali.
---

Aggiungere nuovi permessi e job tramite le rispettive API dedicate prima di assegnarli nelle policy. Non inserirli direttamente nel DTO aggregato di un'entità pubblicata con identificativi generati dal chiamante.

**Why:** il versionamento aggregato presuppone associazioni già registrate per i componenti. Un errore su un nuovo job può arrivare dopo lo spostamento del riferimento nella gerarchia delle definizioni, lasciandolo verso una versione non salvata: queste operazioni non sono atomiche.

**How to apply:** usare creazione permesso, creazione job e aggiornamento policy separati, risolvendo dopo ogni operazione la versione corrente. Dopo un errore controllare anche le relazioni tecniche, non soltanto la definizione principale. Non correggere gli item applicativi per un problema di gerarchia delle definizioni.
