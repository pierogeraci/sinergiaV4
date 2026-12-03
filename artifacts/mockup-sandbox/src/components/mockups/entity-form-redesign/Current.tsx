import snapshot from './_current-snapshot.json';
import './_group.css';

// Exact rendered Angular DOM and matching styles, with scripts/auth/API calls removed.
export function Current() {
  const source = `<!doctype html><html lang="it"><head><meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <style>@import url('https://fonts.googleapis.com/css2?family=Roboto:wght@300;400;500;600;700&family=Material+Icons&display=swap');
    ${snapshot.css}
    body{margin:0;font-family:Roboto,Arial,sans-serif}
    input,textarea{pointer-events:none}
    </style></head><body>${snapshot.html}</body></html>`;
  return <iframe title="Gestione entità attuale — estrazione di sola lettura"
    sandbox="allow-same-origin" srcDoc={source}
    style={{ width: '100%', height: '100vh', border: 0, display: 'block' }} />;
}
