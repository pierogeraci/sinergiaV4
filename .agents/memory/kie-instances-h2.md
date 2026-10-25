---
name: Istanze KIE in H2 in memoria
description: Al riavvio di KIE i container tornano ma le istanze di processo si perdono e gli id ripartono da 1.
---

KIE Server usa il datasource ExampleDS (H2 in memoria). Dopo un riavvio dell'infrastruttura
i container registrati tornano STARTED, ma le istanze di processo spariscono e la
numerazione riparte da 1. L'installer Rocky (install.py) non cambia datasource: stesso
rischio dedotto dal codice, non provato sul server.

**Why:** gli item Sinergia che conservano l'id istanza possono puntare a un'istanza
inesistente o a una nuova istanza con lo stesso numero.
**How to apply:** non dare per persistenti le istanze nei test che attraversano un riavvio;
segnalare il rischio finché non viene configurato un datasource reale.
