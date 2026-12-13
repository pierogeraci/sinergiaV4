# Chiavi del JWT locale (Windows)

`private_pkcs8.pem` e `public.pem` non sono versionati: li genera
`ensure-local-jwt-keys.bat` al primo `call env.local.bat`, se mancano. Serve `openssl` nel
PATH (incluso in Git for Windows). Per rigenerarli cancellare i due file e rilanciare.
Dettagli in `sinergia-infra/config/local-jwt/README.md`.
