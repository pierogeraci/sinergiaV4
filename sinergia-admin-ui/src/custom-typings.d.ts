// Questo file serve a dire a TypeScript che esiste window.__env
interface EnvConfig {
  sinergiaBasePath: string;
  domainUrl: string;
}

interface Window {
  __env: EnvConfig;
}
