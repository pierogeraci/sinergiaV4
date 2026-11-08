---
name: Centralizzazione log Rocky (Loki/Alloy/Grafana)
description: Decisioni e trappole dello script install-observability.py e della pipeline journald→Alloy→Loki→Grafana sul server Rocky.
---
Scelta: journald → Alloy → Loki → Grafana, nessuna modifica al codice; log-manager resta solo per l'audit funzionale (Storia). Lo script è eseguito dall'utente sul server; Grafana resta su loopback per default ma può essere esposto esplicitamente sull'IP LAN.
**Why:** l'utente vuole log centralizzati senza toccare l'applicazione e non vuole che l'agente acceda al server.

Per l'istanza test l'utente ha richiesto anche accesso Grafana da tutti i client LAN: bind esplicito sull'IP server 192.168.2.70 e apertura TCP 3000 solo nella zona firewalld dell'interfaccia LAN. Il tunnel SSH resta l'opzione locale predefinita; nessun port-forward sul router.
**Why:** i client devono poter accedere senza allowlist di singoli IP; limitare l'apertura alla zona LAN evita di esporre intenzionalmente il servizio a interfacce diverse.
**How to apply:** il binding LAN va passato esplicitamente; se i client appartengono a reti diverse, verificare prima il routing/firewalld e non aprire la porta globalmente.

Trappole verificate (non deducibili dal codice):
- L'RPM di Loki fa enable+restart in postinst con config di esempio (0.0.0.0, dati in /tmp). /etc/loki/config.yml è %config(noreplace): scriverlo (e creare utente/dir) PRIMA di `dnf install`.
- install-os.sh scrive journald.conf.d/sinergia-test.conf con SystemMaxUse=1G; i drop-in si applicano in ordine alfabetico → il nostro file deve chiamarsi `zz-...` per prevalere.
- GF_SECURITY_ADMIN_PASSWORD vale solo alla creazione di grafana.db; EnvironmentFile con `-` per poter cancellare il file dopo il cambio password. Reset: `grafana cli ... --configOverrides cfg:default.paths.data=/var/lib/grafana ... --password-from-stdin` (senza override usa homepath/data).
- Livelli Spring: yml imposta `it.csa.sinergia.<modulo>: DEBUG` → serve la variabile del package esatto; BasicBinder (maiuscole) solo via SPRING_APPLICATION_JSON tra apici singoli nell'env file systemd.
- Validazione locale possibile con i binari ufficiali (OBS_LOKI_BIN/OBS_ALLOY_BIN nei test): loki -verify-config, alloy validate, pipeline e2e con loki.source.file. Non provati su Rocky: dnf, systemd, SELinux.

**How to apply:** prima di cambiare la pipeline o le porte rieseguire i test con i binari; non esporre Grafana in LAN senza decisione esplicita dell'utente.
