import {useState} from 'react';
import './_current.css';

// Extracted from sinergia-admin-ui/src/app/modules/auth/auth.component.{html,scss}.
// Authentication, routing and storage are deliberately stubbed in this isolated preview.
export function Current() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [message, setMessage] = useState('');
  return <div className="sg-login-current">
    <div className="auth-container">
      <div className="auth-card">
        <div className="auth-logo">
          <h1>Sinergi@</h1>
          <p className="auth-subtitle">Accedi al pannello di amministrazione</p>
        </div>
        <form className="auth-form" onSubmit={e => {e.preventDefault(); setMessage(!username || !password ? 'Inserire username e password.' : 'Anteprima grafica: nessuna autenticazione reale viene eseguita.');}}>
          <div className="form-field">
            <label htmlFor="current-username">Username</label>
            <input id="current-username" type="text" name="username" value={username} onChange={e => setUsername(e.target.value)} placeholder="Inserire username" autoComplete="username" required />
          </div>
          <div className="form-field">
            <label htmlFor="current-password">Password</label>
            <input id="current-password" type="password" name="password" value={password} onChange={e => setPassword(e.target.value)} placeholder="Inserire password" autoComplete="current-password" required />
          </div>
          {message && <div className="auth-error" role="status">{message}</div>}
          <button type="submit" className="auth-btn">Accedi</button>
        </form>
        <div className="auth-mode-badge"><span>Modalità locale — Keycloak non richiesto</span></div>
      </div>
    </div>
  </div>;
}
