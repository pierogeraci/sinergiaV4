// Logo configurabile per installazione: chiavi LOGO_LOGIN e LOGO_HEADER di
// assets/environment/environment.json (file conservato dagli aggiornamenti).
// Esempio: "LOGO_LOGIN": "/branding/cliente-logo.svg" (cartella del server fuori dalla release).
export const DEFAULT_LOGO = 'assets/images/LogoSinergia.svg';
// Mostrato quando il file indicato manca o il nome e' sbagliato, invece di un'immagine rotta.
// LogoSinergia.svg: i file sinergia-logo* sono esclusi dalla build (ignore in angular.json).
export const FALLBACK_LOGO = 'assets/images/LogoSinergia.svg';

export type LogoKey = 'LOGO_LOGIN' | 'LOGO_HEADER';

export class ConfiguredLogo {
  src: string;

  constructor(env: Record<string, unknown> | undefined, key: LogoKey) {
    const value = env?.[key];
    this.src = typeof value === 'string' && value.trim() ? value.trim() : DEFAULT_LOGO;
  }

  // Una sola sostituzione: se manca anche il logo di riserva non si genera un ciclo di errori.
  useFallback(): void {
    if (this.src !== FALLBACK_LOGO) {
      this.src = FALLBACK_LOGO;
    }
  }
}
