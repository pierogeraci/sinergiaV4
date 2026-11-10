import { useState, type FormEvent } from 'react';
import './login-editorial.css';

export function LoginEditorial() {
  const [language, setLanguage] = useState<'it' | 'en'>('it');
  const [recovery, setRecovery] = useState(false);
  const [visible, setVisible] = useState(false);
  const [remember, setRemember] = useState(false);
  const [notice, setNotice] = useState('');
  const en = language === 'en';
  const t = en
    ? {
        kicker: 'DOCUMENT MANAGEMENT · EUTALIA',
        headline: <>A place for<br />every <em>record.</em></>,
        story: 'A considered home for public projects, protocols and the decisions behind them.',
        index: 'INDEX / 01',
        welcome: 'YOUR WORKSPACE',
        title: recovery ? 'Recover access.' : 'Sign in to Eutalia.',
        description: recovery ? 'We’ll prepare a recovery request for your organization.' : 'Use your organization account to continue.',
        identity: recovery ? 'Work email' : 'Username',
        identityPlaceholder: recovery ? 'name@organization.gov.it' : 'Your username',
        password: 'Password',
        remember: 'Keep me signed in',
        forgot: 'Forgot password?',
        show: visible ? 'HIDE' : 'SHOW',
        submit: recovery ? 'REQUEST INSTRUCTIONS' : 'ENTER DOCUMENTALE',
        back: '← Back to sign in',
        privacy: 'RESTRICTED ACCESS · ORGANIZATION ACCOUNT',
        note: recovery ? 'Recovery preview only — no email was sent.' : 'Design preview only — authentication was not performed.'
      }
    : {
        kicker: 'GESTIONE DOCUMENTALE · EUTALIA',
        headline: <>Ogni atto,<br />al suo <em>posto.</em></>,
        story: 'Una casa ordinata per progetti pubblici, protocolli e decisioni che contano.',
        index: 'INDICE / 01',
        welcome: 'IL TUO SPAZIO DI LAVORO',
        title: recovery ? 'Recupera l’accesso.' : 'Accedi a Eutalia.',
        description: recovery ? 'Prepareremo la richiesta per la tua organizzazione.' : 'Usa il tuo account aziendale per continuare.',
        identity: recovery ? 'Email di lavoro' : 'Nome utente',
        identityPlaceholder: recovery ? 'nome@ente.gov.it' : 'Il tuo nome utente',
        password: 'Password',
        remember: 'Resta connesso',
        forgot: 'Password dimenticata?',
        show: visible ? 'NASCONDI' : 'MOSTRA',
        submit: recovery ? 'RICHIEDI ISTRUZIONI' : 'ENTRA NEL DOCUMENTALE',
        back: '← Torna all’accesso',
        privacy: 'ACCESSO RISERVATO · ACCOUNT AZIENDALE',
        note: recovery ? 'Anteprima: non è stata inviata alcuna email.' : 'Anteprima grafica: non è stata eseguita alcuna autenticazione.'
      };

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setNotice(t.note);
  }

  return (
    <main className="el-editorial">
      <aside className="el-editorial__side">
        <div className="el-editorial__masthead">
          <img src="/__mockup/images/eutalia-login-logo.svg" alt="Eutalia" />
          <span>{t.index}</span>
        </div>
        <div className="el-editorial__story">
          <span className="el-editorial__kicker">{t.kicker}</span>
          <h1>{t.headline}</h1>
          <p>{t.story}</p>
        </div>
        <div className="el-editorial__colophon">
          <span>MEF&nbsp; / &nbsp;EUTALIA</span>
          <span>GESTIONE · PROTOCOLLO · PROGETTI</span>
        </div>
      </aside>

      <section className="el-editorial__page" aria-labelledby="el-editorial-title">
        <header className="el-editorial__tools">
          <span><i /> {t.welcome}</span>
          <div className="el-editorial__language" aria-label={en ? 'Language' : 'Lingua'}>
            <button type="button" className={!en ? 'is-active' : ''} onClick={() => { setLanguage('it'); setNotice(''); }} aria-pressed={!en}>IT</button>
            <span>/</span>
            <button type="button" className={en ? 'is-active' : ''} onClick={() => { setLanguage('en'); setNotice(''); }} aria-pressed={en}>EN</button>
          </div>
        </header>

        <div className="el-editorial__content">
          <div className="el-editorial__number">01 <span>—</span> ACCESSO</div>
          <h2 id="el-editorial-title">{t.title}</h2>
          <p className="el-editorial__description">{t.description}</p>

          <form className="el-editorial__form" onSubmit={submit}>
            <label className="el-editorial__field">
              <span>{t.identity}</span>
              <input type={recovery ? 'email' : 'text'} autoComplete={recovery ? 'email' : 'username'} placeholder={t.identityPlaceholder} required />
            </label>
            {!recovery && (
              <label className="el-editorial__field">
                <span>{t.password}</span>
                <div className="el-editorial__password">
                  <input type={visible ? 'text' : 'password'} autoComplete="current-password" placeholder="••••••••••••" required />
                  <button type="button" onClick={() => setVisible(!visible)}>{t.show}</button>
                </div>
              </label>
            )}
            {!recovery && (
              <div className="el-editorial__options">
                <label><input type="checkbox" checked={remember} onChange={e => setRemember(e.target.checked)} /> <span>{t.remember}</span></label>
                <button type="button" onClick={() => { setRecovery(true); setNotice(''); }}>{t.forgot}</button>
              </div>
            )}
            {notice && <p className="el-editorial__notice" role="status">{notice}</p>}
            <button className="el-editorial__submit" type="submit">
              <span>{t.submit}</span><b aria-hidden="true">↗</b>
            </button>
            {recovery && <button className="el-editorial__back" type="button" onClick={() => { setRecovery(false); setNotice(''); }}>{t.back}</button>}
          </form>
        </div>

        <footer className="el-editorial__footer">
          <span>{t.privacy}</span><span>© EUTALIA · 2026</span>
        </footer>
      </section>
    </main>
  );
}

export default LoginEditorial;
