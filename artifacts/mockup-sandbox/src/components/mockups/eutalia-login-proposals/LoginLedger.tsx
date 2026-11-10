import { useState, type FormEvent } from 'react';
import './login-ledger.css';

export function LoginLedger() {
  const [language, setLanguage] = useState<'it' | 'en'>('it');
  const [recovery, setRecovery] = useState(false);
  const [visible, setVisible] = useState(false);
  const [remember, setRemember] = useState(false);
  const [notice, setNotice] = useState('');
  const en = language === 'en';
  const t = en
    ? {
        desk: 'DIGITAL RECORDS OFFICE', eyebrow: 'ORGANIZATION ACCESS', title: recovery ? 'Recover your account' : 'Welcome to your desk',
        intro: recovery ? 'Enter your work address for account recovery.' : 'Your projects, protocols and working files—one organized view.',
        user: recovery ? 'WORK EMAIL' : 'USERNAME', placeholder: recovery ? 'name@organization.gov.it' : 'Enter your username',
        password: 'PASSWORD', remember: 'Remember this device', forgot: 'Forgot password?',
        visibility: visible ? 'HIDE' : 'SHOW', submit: recovery ? 'SEND RECOVERY REQUEST' : 'SIGN IN',
        back: '← Return to sign in', note: recovery ? 'Preview only — no message was sent.' : 'Preview only — no authentication was performed.',
        sideTitle: <>Your work,<br />well <em>arranged.</em></>, sideCopy: 'A clear route through every document, decision and deadline.',
        section: 'WORKSPACE / AUTHENTICATION', classification: 'SECURE WORKSPACE'
      }
    : {
        desk: 'UFFICIO DOCUMENTALE DIGITALE', eyebrow: 'ACCESSO ORGANIZZAZIONE', title: recovery ? 'Recupera il tuo account' : 'Il tuo spazio di lavoro',
        intro: recovery ? 'Inserisci l’indirizzo di lavoro per avviare il recupero.' : 'Progetti, protocolli e documenti di lavoro: tutto in ordine.',
        user: recovery ? 'EMAIL DI LAVORO' : 'NOME UTENTE', placeholder: recovery ? 'nome@ente.gov.it' : 'Inserisci il tuo nome utente',
        password: 'PASSWORD', remember: 'Ricorda questo dispositivo', forgot: 'Password dimenticata?',
        visibility: visible ? 'NASCONDI' : 'MOSTRA', submit: recovery ? 'INVIA RICHIESTA' : 'ACCEDI',
        back: '← Torna all’accesso', note: recovery ? 'Anteprima: non è stato inviato alcun messaggio.' : 'Anteprima: non è stata eseguita alcuna autenticazione.',
        sideTitle: <>Il lavoro,<br /><em>in ordine.</em></>, sideCopy: 'Una strada chiara tra documenti, decisioni e scadenze.',
        section: 'SPAZIO DI LAVORO / ACCESSO', classification: 'SPAZIO RISERVATO'
      };

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setNotice(t.note);
  }

  return (
    <main className="el-ledger">
      <header className="el-ledger__header">
        <div className="el-ledger__brand">
          <img src="/__mockup/images/eutalia-login-logo.svg" alt="Eutalia" />
          <span>{t.desk}</span>
        </div>
        <div className="el-ledger__language" aria-label={en ? 'Language' : 'Lingua'}>
          <button className={!en ? 'is-active' : ''} type="button" onClick={() => { setLanguage('it'); setNotice(''); }} aria-pressed={!en}>IT</button>
          <span>/</span>
          <button className={en ? 'is-active' : ''} type="button" onClick={() => { setLanguage('en'); setNotice(''); }} aria-pressed={en}>EN</button>
        </div>
      </header>
      <div className="el-ledger__rule"><span>01</span><i /><span>{t.section}</span><i /><span>2026</span></div>
      <section className="el-ledger__body" aria-labelledby="el-ledger-title">
        <aside className="el-ledger__intro">
          <div className="el-ledger__stamp"><span>E</span><small>EU</small></div>
          <span className="el-ledger__eyebrow">EUTALIA / DOCUMENTALE</span>
          <h1>{t.sideTitle}</h1>
          <p>{t.sideCopy}</p>
          <div className="el-ledger__list">
            <div><span>01</span><span>Protocolli</span><b>↗</b></div>
            <div><span>02</span><span>Progetti</span><b>↗</b></div>
            <div><span>03</span><span>Workflow</span><b>↗</b></div>
          </div>
        </aside>
        <section className="el-ledger__form-wrap">
          <div className="el-ledger__form-top"><span>{t.eyebrow}</span><span>01 — 03</span></div>
          <h2 id="el-ledger-title">{t.title}</h2>
          <p className="el-ledger__form-intro">{t.intro}</p>
          <form className="el-ledger__form" onSubmit={submit}>
            <label>
              <span><b>01</b>{t.user}</span>
              <input type={recovery ? 'email' : 'text'} autoComplete={recovery ? 'email' : 'username'} placeholder={t.placeholder} required />
            </label>
            {!recovery && <label>
              <span><b>02</b>{t.password}</span>
              <div className="el-ledger__password">
                <input type={visible ? 'text' : 'password'} autoComplete="current-password" placeholder="••••••••••••" required />
                <button type="button" onClick={() => setVisible(!visible)}>{t.visibility}</button>
              </div>
            </label>}
            {!recovery && <div className="el-ledger__options">
              <label><input type="checkbox" checked={remember} onChange={e => setRemember(e.target.checked)} />{t.remember}</label>
              <button type="button" onClick={() => { setRecovery(true); setNotice(''); }}>{t.forgot}</button>
            </div>}
            {notice && <p className="el-ledger__notice" role="status">{notice}</p>}
            <button className="el-ledger__submit" type="submit"><span>{t.submit}</span><span aria-hidden="true">→</span></button>
            {recovery && <button className="el-ledger__back" type="button" onClick={() => { setRecovery(false); setNotice(''); }}>{t.back}</button>}
          </form>
          <div className="el-ledger__secure"><span>●</span>{t.classification}</div>
        </section>
      </section>
      <footer className="el-ledger__footer"><span>MEF&nbsp; / &nbsp;EUTALIA</span><span>PIATTAFORMA DI GESTIONE DOCUMENTALE</span><span>© 2026</span></footer>
    </main>
  );
}

export default LoginLedger;
