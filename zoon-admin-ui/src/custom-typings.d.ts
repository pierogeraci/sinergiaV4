// Questo file serve a dire a TypeScript che esiste window.__env
interface EnvConfig {
  zoonBasePath: string;
  domainUrl: string;
}

interface Window {
  __env: EnvConfig;
}
