import { useState, type FormEvent } from 'react';
import './login.css';

export function Login() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [remember, setRemember] = useState(false);
  const [visible, setVisible] = useState(false);
  const [language, setLanguage] = useState<'it' | 'en'>('it');
  const [recovery, setRecovery] = useState(false);
  const [notice, setNotice] = useState('');
  const en = language === 'en';

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setNotice(recovery
      ? (en ? 'Recovery request preview — no email was sent.' : 'Anteprima della richiesta: non è stata inviata alcuna email.')
      : (en ? 'Preview only — no authentication was performed.' : 'Anteprima grafica: non è stata eseguita alcuna autenticazione.'));
  }

  return (
    <main className="eutalia-login">
      <aside className="eutalia-login__brand">
        <div className="eutalia-login__brand-inner">
          <img className="eutalia-login__logo" src="/__mockup/images/eutalia-login-logo.svg" alt="Eutalia — studiare sviluppo MEF" />
          <div className="eutalia-login__story">
            <span className="eutalia-login__kicker">DOCUMENTALE · EUTALIA</span>
            <h1>{en ? 'Everything in its place.' : 'Ogni documento, al suo posto.'}</h1>
            <p>{en ? 'A single workspace for records, protocols and project workflows.' : 'Un unico spazio di lavoro per istanze, protocolli e workflow di progetto.'}</p>
            <div className="eutalia-login__line" />
            <ul>
              <li>{en ? 'Find and consult records quickly' : 'Trova e consulta le istanze con facilità'}</li>
              <li>{en ? 'Create documents with guided steps' : 'Crea documenti con procedure guidate'}</li>
              <li>{en ? 'Keep track of every workflow' : 'Segui ogni passaggio del workflow'}</li>
            </ul>
          </div>
          <span className="eutalia-login__edition">PIATTAFORMA DI GESTIONE DEI PROGETTI</span>
        </div>
      </aside>

      <section className="eutalia-login__panel" aria-labelledby="login-title">
        <div className="eutalia-login__panel-inner">
          <div className="eutalia-login__language" aria-label={en ? 'Language' : 'Lingua'}>
            <button type="button" className={language === 'it' ? 'active' : ''} onClick={() => { setLanguage('it'); setNotice(''); }} aria-pressed={language === 'it'}>IT</button>
            <span aria-hidden="true">/</span>
            <button type="button" className={language === 'en' ? 'active' : ''} onClick={() => { setLanguage('en'); setNotice(''); }} aria-pressed={language === 'en'}>EN</button>
          </div>

          <div className="eutalia-login__intro">
            <span className="eutalia-login__eyebrow">{en ? 'WELCOME BACK' : 'BENTORNATO'}</span>
            <h2 id="login-title">{recovery ? (en ? 'Reset password' : 'Recupera la password') : (en ? 'Sign in' : 'Accedi')}</h2>
            <p>{recovery ? (en ? 'Enter your work email to receive recovery instructions.' : 'Inserisci la tua email di lavoro per ricevere le istruzioni.') : (en ? 'Sign in with your organization credentials.' : 'Accedi con le credenziali della tua organizzazione.')}</p>
          </div>

          <form className="eutalia-login__form" onSubmit={submit}>
            {recovery ? (
              <label className="eutalia-login__field">
                <span>{en ? 'Work email' : 'Email di lavoro'}</span>
                <input type="email" autoComplete="email" placeholder="nome@organizzazione.it" required />
              </label>
            ) : <>
              <label className="eutalia-login__field">
                <span>{en ? 'Username' : 'Nome utente'}</span>
                <input type="text" autoComplete="username" value={username} onChange={e => { setUsername(e.target.value); setNotice(''); }} placeholder={en ? 'Enter your username' : 'Inserisci il tuo nome utente'} required />
              </label>
              <label className="eutalia-login__field">
                <span>{en ? 'Password' : 'Password'}</span>
                <div className="eutalia-login__password">
                  <input type={visible ? 'text' : 'password'} autoComplete="current-password" value={password} onChange={e => { setPassword(e.target.value); setNotice(''); }} placeholder="••••••••••••" required />
                  <button type="button" onClick={() => setVisible(!visible)} aria-label={visible ? (en ? 'Hide password' : 'Nascondi password') : (en ? 'Show password' : 'Mostra password')}>{visible ? 'NASCONDI' : 'MOSTRA'}</button>
                </div>
              </label>
              <div className="eutalia-login__options">
                <label className="eutalia-login__remember"><input type="checkbox" checked={remember} onChange={e => setRemember(e.target.checked)} /><span>{en ? 'Remember me' : 'Ricordami'}</span></label>
                <button type="button" className="eutalia-login__text-button" onClick={() => { setRecovery(true); setNotice(''); }}>{en ? 'Forgot password?' : 'Password dimenticata?'}</button>
              </div>
            </>}
            {notice && <p className="eutalia-login__notice" role="status">{notice}</p>}
            <button className="eutalia-login__submit" type="submit">{recovery ? (en ? 'SEND INSTRUCTIONS' : 'INVIA ISTRUZIONI') : (en ? 'SIGN IN' : 'ENTRA')}<span aria-hidden="true">→</span></button>
            {recovery && <button type="button" className="eutalia-login__back" onClick={() => { setRecovery(false); setNotice(''); }}>{en ? '← Back to sign in' : '← Torna all’accesso'}</button>}
          </form>

          <footer className="eutalia-login__footer">
            <span className="eutalia-login__footer-mark" aria-hidden="true">E</span>
            <div>{en ? '© 2026 Eutalia · All rights reserved.' : '© 2026 Eutalia · Tutti i diritti riservati.'}</div>
            <small>{en ? 'Document Management Platform · Version 1.0.0' : 'Piattaforma di gestione documentale · Versione 1.0.0'}</small>
          </footer>
        </div>
      </section>
    </main>
  );
}

export default Login;
