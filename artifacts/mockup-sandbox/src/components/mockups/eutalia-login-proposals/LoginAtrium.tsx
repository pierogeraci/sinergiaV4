import { useState, type FormEvent } from 'react';
import './login-atrium.css';

export function LoginAtrium() {
  const [language, setLanguage] = useState<'it' | 'en'>('it');
  const [recovery, setRecovery] = useState(false);
  const [visible, setVisible] = useState(false);
  const [remember, setRemember] = useState(false);
  const [notice, setNotice] = useState('');
  const en = language === 'en';
  const t = en
    ? {
        label: 'EUTALIA / DOCUMENTALE', title: <>Make room<br />for <i>good work.</i></>, intro: 'A calm place to move a project forward.', welcome: 'WELCOME BACK',
        login: recovery ? 'Restore access' : 'Sign in', detail: recovery ? 'Receive account recovery instructions at your work email.' : 'Continue with your organization credentials.',
        identity: recovery ? 'Work email' : 'Username', placeholder: recovery ? 'name@organization.gov.it' : 'Your username',
        password: 'Password', show: visible ? 'Hide' : 'Show', remember: 'Keep me signed in', forgot: 'Need a reset?',
        action: recovery ? 'SEND INSTRUCTIONS' : 'CONTINUE', back: '← Back to sign in', notice: recovery ? 'Preview only — no email was sent.' : 'Preview only — sign-in was not submitted.'
      }
    : {
        label: 'EUTALIA / DOCUMENTALE', title: <>Un posto<br />per il lavoro <i>buono.</i></>, intro: 'Uno spazio sereno per portare avanti i progetti.', welcome: 'BENTORNATO',
        login: recovery ? 'Ripristina l’accesso' : 'Accedi', detail: recovery ? 'Ricevi le istruzioni all’email di lavoro.' : 'Continua con le credenziali della tua organizzazione.',
        identity: recovery ? 'Email di lavoro' : 'Nome utente', placeholder: recovery ? 'nome@ente.gov.it' : 'Il tuo nome utente',
        password: 'Password', show: visible ? 'Nascondi' : 'Mostra', remember: 'Resta connesso', forgot: 'Hai bisogno di aiuto?',
        action: recovery ? 'INVIA ISTRUZIONI' : 'ENTRA NEL DOCUMENTALE', back: '← Torna all’accesso', notice: recovery ? 'Anteprima: non è stata inviata alcuna email.' : 'Anteprima: non è stato eseguito alcun accesso.'
      };

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setNotice(t.notice);
  }

  return (
    <main className="el-atrium">
      <header className="el-atrium__top">
        <div className="el-atrium__brand">
          <img src="/__mockup/images/eutalia-login-logo.svg" alt="Eutalia" />
          <span>{t.label}</span>
        </div>
        <div className="el-atrium__language" aria-label={en ? 'Language' : 'Lingua'}>
          <button type="button" className={!en ? 'is-active' : ''} onClick={() => { setLanguage('it'); setNotice(''); }} aria-pressed={!en}>IT</button>
          <span>·</span>
          <button type="button" className={en ? 'is-active' : ''} onClick={() => { setLanguage('en'); setNotice(''); }} aria-pressed={en}>EN</button>
        </div>
      </header>

      <section className="el-atrium__stage" aria-labelledby="el-atrium-title">
        <div className="el-atrium__message">
          <div className="el-atrium__orbit" aria-hidden="true"><span /><i /></div>
          <span className="el-atrium__eyebrow">{t.welcome}</span>
          <h1 id="el-atrium-title">{t.title}</h1>
          <p>{t.intro}</p>
          <div className="el-atrium__caption"><b>01</b><span>PROTOCOLLI</span><i /><b>02</b><span>PROGETTI</span></div>
        </div>

        <section className="el-atrium__card" aria-label={t.login}>
          <div className="el-atrium__card-top"><span><i /> EUTALIA · ACCESSO</span><span>01 / 01</span></div>
          <h2>{t.login}</h2>
          <p className="el-atrium__detail">{t.detail}</p>
          <form className="el-atrium__form" onSubmit={submit}>
            <label>
              <span>{t.identity}</span>
              <input type={recovery ? 'email' : 'text'} autoComplete={recovery ? 'email' : 'username'} placeholder={t.placeholder} required />
            </label>
            {!recovery && <label>
              <span>{t.password}</span>
              <div className="el-atrium__password">
                <input type={visible ? 'text' : 'password'} autoComplete="current-password" placeholder="••••••••••••" required />
                <button type="button" onClick={() => setVisible(!visible)} aria-label={t.show}>{t.show}</button>
              </div>
            </label>}
            {!recovery && <div className="el-atrium__options">
              <label><input type="checkbox" checked={remember} onChange={e => setRemember(e.target.checked)} /><span>{t.remember}</span></label>
              <button type="button" onClick={() => { setRecovery(true); setNotice(''); }}>{t.forgot}</button>
            </div>}
            {notice && <p className="el-atrium__notice" role="status">{notice}</p>}
            <button className="el-atrium__submit" type="submit"><span>{t.action}</span><span aria-hidden="true">↗</span></button>
            {recovery && <button className="el-atrium__back" type="button" onClick={() => { setRecovery(false); setNotice(''); }}>{t.back}</button>}
          </form>
          <footer className="el-atrium__card-footer"><span>ACCESSO RISERVATO</span><span>© EUTALIA 2026</span></footer>
        </section>
      </section>
      <footer className="el-atrium__bottom"><span>PIATTAFORMA DI GESTIONE DOCUMENTALE</span><span>MEF&nbsp; / &nbsp;EUTALIA</span></footer>
    </main>
  );
}

export default LoginAtrium;
