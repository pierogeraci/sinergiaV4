import { useState, type FormEvent } from 'react';
import sinergiaWordmark from '../sinergia-admin-home/assets/sinergia-wordmark.svg';
import './_accesso-essenziale.css';

export function AccessoEssenziale() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [message, setMessage] = useState('');
  const [passwordVisible, setPasswordVisible] = useState(false);

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!username.trim() || !password) {
      setMessage('Inserire username e password.');
      return;
    }
    setMessage('Anteprima grafica: nessuna autenticazione reale viene eseguita.');
  }

  return (
    <main className="sg-essential">
      <header className="sg-essential__header">
        <img className="sg-essential__logo" src={sinergiaWordmark} alt="Sinergia" />
        <div className="sg-essential__mode">
          <span className="sg-essential__mode-dot" aria-hidden="true" />
          Modalità locale
        </div>
      </header>

      <div className="sg-essential__layout">
        <section className="sg-essential__form-panel" aria-labelledby="sg-essential-title">
          <div className="sg-essential__eyebrow">
            <span className="sg-essential__eyebrow-rule" aria-hidden="true" />
            PANNELLO DI AMMINISTRAZIONE
          </div>
          <h1 id="sg-essential-title">Bentornato.</h1>
          <p className="sg-essential__intro">Accedi per continuare a lavorare in Sinergia.</p>

          <form className="sg-essential__form" onSubmit={handleSubmit}>
            <div className="sg-essential__field">
              <label htmlFor="essential-username">Username</label>
              <input
                id="essential-username"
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
            <div className="sg-essential__field">
              <label htmlFor="essential-password">Password</label>
              <div className="sg-essential__password-wrap">
                <input
                  id="essential-password"
                  name="password"
                  type={passwordVisible ? 'text' : 'password'}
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
                  className="sg-essential__visibility"
                  type="button"
                  aria-label={passwordVisible ? 'Nascondi password' : 'Mostra password'}
                  aria-pressed={passwordVisible}
                  onClick={() => setPasswordVisible((visible) => !visible)}
                >
                  {passwordVisible ? (
                    <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 3l18 18M10.6 10.7a2 2 0 002.7 2.7M9.9 5.2A10.8 10.8 0 0112 5c5.2 0 8.7 4.4 9.5 6-.3.6-1.2 1.8-2.6 2.9M6.2 6.3C4.2 7.6 3 9.5 2.5 11c.8 1.6 4.3 6 9.5 6 1 0 1.9-.2 2.7-.5" /></svg>
                  ) : (
                    <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6z" /><circle cx="12" cy="12" r="2.5" /></svg>
                  )}
                </button>
              </div>
            </div>

            {message && <p className="sg-essential__message" role="status">{message}</p>}
            <button className="sg-essential__submit" type="submit">
              Accedi
              <svg viewBox="0 0 20 20" aria-hidden="true"><path d="M4 10h11M10 5l5 5-5 5" /></svg>
            </button>
          </form>

          <p className="sg-essential__local-note">
            Accesso locale <span aria-hidden="true">·</span> Keycloak non richiesto
          </p>
        </section>

        <aside className="sg-essential__visual" aria-hidden="true">
          <div className="sg-essential__visual-top">
            <span>AREA RISERVATA</span>
            <span className="sg-essential__visual-index">01 / 01</span>
          </div>
          <div className="sg-essential__monogram">
            <span className="sg-essential__monogram-line sg-essential__monogram-line--one" />
            <span className="sg-essential__monogram-line sg-essential__monogram-line--two" />
            <span className="sg-essential__monogram-line sg-essential__monogram-line--three" />
            <span className="sg-essential__monogram-line sg-essential__monogram-line--four" />
            <span className="sg-essential__monogram-center">S</span>
          </div>
          <div className="sg-essential__visual-bottom">
            <span>Sinergia</span>
            <span>Configurazione · Accessi · Regole</span>
          </div>
        </aside>
      </div>

      <footer className="sg-essential__footer">
        <span>Sinergia</span>
        <span>Accesso all’ambiente di lavoro</span>
      </footer>
    </main>
  );
}
