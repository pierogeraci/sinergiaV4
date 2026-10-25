import { useState, type FormEvent } from 'react';
import sinergiaWordmark from '../sinergia-admin-home/assets/sinergia-wordmark.svg';
import './spazio-di-lavoro.css';

export function SpazioDiLavoro() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [message, setMessage] = useState('');

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setMessage(
      !username || !password
        ? 'Inserire username e password.'
        : 'Anteprima grafica: nessuna autenticazione reale viene eseguita.',
    );
  }

  return (
    <main className="sg-workspace">
      <aside className="sg-workspace-rail" aria-label="Sinergia">
        <div className="sg-workspace-rail-top">
          <img className="sg-workspace-logo" src={sinergiaWordmark} alt="Sinergia" />
          <span className="sg-workspace-product">AMMINISTRAZIONE</span>
        </div>

        <div className="sg-workspace-story">
          <div className="sg-workspace-mark" aria-hidden="true">
            <span />
            <span />
            <span />
            <span />
          </div>
          <p className="sg-workspace-kicker">Il tuo spazio di lavoro</p>
          <h1>Le attività<br />iniziano da qui.</h1>
          <p className="sg-workspace-description">
            Configurazione, accessi e processi aziendali: entra nel pannello di
            amministrazione.
          </p>
        </div>

        <div className="sg-workspace-rail-footer">
          <span className="sg-workspace-rule" />
          <span>Una piattaforma, le tue regole.</span>
        </div>
      </aside>

      <section className="sg-workspace-main" aria-labelledby="sg-workspace-title">
        <header className="sg-workspace-mobile-brand">
          <img src={sinergiaWordmark} alt="Sinergia" />
          <span>AMMINISTRAZIONE</span>
        </header>

        <div className="sg-workspace-form-wrap">
          <div className="sg-workspace-section-label">
            <span className="sg-workspace-section-line" aria-hidden="true" />
            ACCESSO AMMINISTRATORI
          </div>
          <h2 id="sg-workspace-title">Bentornato</h2>
          <p className="sg-workspace-intro">Accedi al pannello di amministrazione.</p>

          <form className="sg-workspace-form" onSubmit={handleSubmit}>
            <div className="sg-workspace-field">
              <label htmlFor="workspace-username">Username</label>
              <input
                id="workspace-username"
                name="username"
                type="text"
                autoComplete="username"
                placeholder="Inserire username"
                value={username}
                onChange={(event) => {
                  setUsername(event.target.value);
                  setMessage('');
                }}
                required
              />
            </div>

            <div className="sg-workspace-field">
              <label htmlFor="workspace-password">Password</label>
              <div className="sg-workspace-password">
                <input
                  id="workspace-password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  placeholder="Inserire password"
                  value={password}
                  onChange={(event) => {
                    setPassword(event.target.value);
                    setMessage('');
                  }}
                  required
                />
                <button
                  className="sg-workspace-reveal"
                  type="button"
                  aria-label={showPassword ? 'Nascondi password' : 'Mostra password'}
                  aria-pressed={showPassword}
                  onClick={() => setShowPassword((visible) => !visible)}
                >
                  {showPassword ? (
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M3 3l18 18M10.6 10.7a2 2 0 002.7 2.7M9.9 5.3A10.8 10.8 0 0112 5c5.2 0 8.5 5 9.4 6.5a.9.9 0 010 1c-.4.7-1.1 1.6-2.1 2.5M6.2 6.2c-1.8 1.2-3 2.8-3.6 4.3a1 1 0 000 1c.9 1.5 4.2 6.5 9.4 6.5 1 0 1.9-.2 2.7-.5" />
                    </svg>
                  ) : (
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M2.6 12s3.3-6.5 9.4-6.5 9.4 6.5 9.4 6.5-3.3 6.5-9.4 6.5S2.6 12 2.6 12z" />
                      <circle cx="12" cy="12" r="2.5" />
                    </svg>
                  )}
                </button>
              </div>
            </div>

            {message && (
              <div className="sg-workspace-message" role="status" aria-live="polite">
                <span className="sg-workspace-message-mark" aria-hidden="true">i</span>
                {message}
              </div>
            )}

            <button className="sg-workspace-submit" type="submit">
              <span>Accedi</span>
              <svg viewBox="0 0 20 20" aria-hidden="true">
                <path d="M4 10h11M10 5l5 5-5 5" />
              </svg>
            </button>
          </form>

          <div className="sg-workspace-mode">
            <span className="sg-workspace-mode-indicator" aria-hidden="true" />
            Modalità locale — Keycloak non richiesto
          </div>
        </div>

        <footer className="sg-workspace-footer">
          <span>Sinergia</span>
          <span className="sg-workspace-footer-separator" aria-hidden="true">/</span>
          <span>Area amministrativa</span>
        </footer>
      </section>
    </main>
  );
}
