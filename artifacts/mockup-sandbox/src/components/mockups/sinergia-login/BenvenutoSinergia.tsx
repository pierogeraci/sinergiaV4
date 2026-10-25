import { useState, type FormEvent } from 'react';
import sinergiaWordmark from '../sinergia-admin-home/assets/sinergia-wordmark.svg';
import './benvenuto-sinergia.css';

export function BenvenutoSinergia() {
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
    <main className="sg-welcome">
      <div className="sg-welcome__frame">
        <header className="sg-welcome__header">
          <img src={sinergiaWordmark} alt="Sinergia" />
          <span className="sg-welcome__header-note">Area amministrativa</span>
        </header>

        <div className="sg-welcome__content">
          <section className="sg-welcome__intro" aria-labelledby="welcome-title">
            <div className="sg-welcome__orbital" aria-hidden="true">
              <span className="sg-welcome__orbit sg-welcome__orbit--one" />
              <span className="sg-welcome__orbit sg-welcome__orbit--two" />
              <span className="sg-welcome__core">S</span>
              <span className="sg-welcome__satellite sg-welcome__satellite--a" />
              <span className="sg-welcome__satellite sg-welcome__satellite--b" />
              <span className="sg-welcome__satellite sg-welcome__satellite--c" />
            </div>
            <p className="sg-welcome__eyebrow"><span /> Il tuo spazio di lavoro</p>
            <h1 id="welcome-title">Bentornato<br />in Sinergia.</h1>
            <p className="sg-welcome__description">
              Accedi al pannello di amministrazione per continuare il tuo lavoro.
            </p>
            <div className="sg-welcome__rule" />
            <p className="sg-welcome__quiet">Configurazione. Accessi. Flussi di lavoro.</p>
          </section>

          <section className="sg-welcome__access" aria-labelledby="access-title">
            <div className="sg-welcome__access-heading">
              <span className="sg-welcome__step">ACCESSO</span>
              <h2 id="access-title">Entra nel tuo account</h2>
              <p>Inserisci le tue credenziali per proseguire.</p>
            </div>
            <form className="sg-welcome__form" onSubmit={handleSubmit}>
              <div className="sg-welcome__field">
                <label htmlFor="welcome-username">Username</label>
                <input
                  id="welcome-username"
                  name="username"
                  type="text"
                  autoComplete="username"
                  placeholder="Inserire username"
                  value={username}
                  onChange={(event) => setUsername(event.target.value)}
                  required
                />
              </div>
              <div className="sg-welcome__field">
                <label htmlFor="welcome-password">Password</label>
                <div className="sg-welcome__password">
                  <input
                    id="welcome-password"
                    name="password"
                    type={showPassword ? 'text' : 'password'}
                    autoComplete="current-password"
                    placeholder="Inserire password"
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    required
                  />
                  <button
                    className="sg-welcome__visibility"
                    type="button"
                    aria-label={showPassword ? 'Nascondi password' : 'Mostra password'}
                    aria-pressed={showPassword}
                    onClick={() => setShowPassword((visible) => !visible)}
                  >
                    {showPassword ? 'Nascondi' : 'Mostra'}
                  </button>
                </div>
              </div>
              {message && <p className="sg-welcome__message" role="status">{message}</p>}
              <button className="sg-welcome__submit" type="submit">
                <span>Accedi</span><span aria-hidden="true">→</span>
              </button>
            </form>
            <p className="sg-welcome__mode"><span aria-hidden="true" /> Modalità locale — Keycloak non richiesto</p>
          </section>
        </div>

        <footer className="sg-welcome__footer">
          <span>Sinergia</span>
          <span>Accesso amministrativo</span>
        </footer>
      </div>
    </main>
  );
}
