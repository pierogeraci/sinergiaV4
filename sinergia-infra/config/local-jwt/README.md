# Chiavi del JWT locale

Questa cartella contiene le chiavi RSA usate con `AUTH_MODE=local` (sinergia-engine firma i
token, gli altri servizi li verificano) e per i token di integrazione di sinergia-api e
sinergia-client-api.

Le chiavi **non sono versionate** (`*.pem` è in `.gitignore`): il repository è pubblico, e le
chiavi presenti nella cronologia Git fino a dicembre 2026 vanno considerate compromesse e non
più usate.

| File | Uso |
|---|---|
| `private_pkcs8.pem` | Chiave privata RSA 2048, formato PKCS#8: firma dei JWT |
| `public.pem` | Chiave pubblica: verifica dei JWT |

## Generazione

Avviene da sola al primo avvio, se i file mancano, tramite
`sinergia-infra/scripts/ensure-local-jwt-keys.sh`, richiamato da:

- `sinergia-infra/scripts/require-new-runtime.sh` (workflow Replit, `start-all.sh`, `start-local.sh`);
- `sinergia-infra/local/env.local.sh` (esecuzione locale su Linux e macOS);
- `sinergia-infra/local-windows/env.local.bat` tramite `ensure-local-jwt-keys.bat`, che
  scrive in `local-windows/keys/` (serve `openssl` nel PATH, incluso in Git for Windows).

A mano: `bash sinergia-infra/scripts/ensure-local-jwt-keys.sh [cartella]`.

## Rigenerazione

Cancellare i file `.pem` e riavviare i servizi: i token già emessi diventano non validi e
gli utenti devono rifare il login. Le chiavi di integrazione emesse con
`sinergia-client-api/scripts/integration-keys.py` vanno riemesse.
