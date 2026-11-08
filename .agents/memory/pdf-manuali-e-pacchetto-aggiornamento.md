---
name: PDF dei manuali e pacchetto di aggiornamento Rocky
description: come generare i PDF dei manuali e lo ZIP di aggiornamento senza ripetere i tentativi falliti
---
- PDF: `docs/manuale-admin/genera-pdf.py --source X.md --output X.pdf --title ... --subtitle ... --edition ...` (reportlab/svglib installati con uv). Gestisce le ancore `<a id>` del Markdown.
- ZIP aggiornamento: build-update-package.py richiede log `update-build-NOME.log` con BUILD SUCCESS e jar < 1 h; poi build-full-update-package.py (guida: aggiornamento-rocky-build-e-schema.md).
- Servizi con JDK 11 (cache/jdk11), engine con JDK 24; sinergia-entity ha test che non compilano su JDK 11 (Stream.toList): usare -Dmaven.test.skip=true.
- Lanciare le build lunghe con run_in_background del tool: un nohup in una chiamata normale viene ucciso.
**Why:** tentativi sprecati in sessione; **How to apply:** riusare questa sequenza.
