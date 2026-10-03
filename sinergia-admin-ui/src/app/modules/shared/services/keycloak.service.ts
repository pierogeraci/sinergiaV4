import { Inject, Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { ENV } from '../../../../main';
import { EnvironmentService } from './environment.service';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { CurrentUserContextService } from './current-user-context.service';

const LOCAL_TOKEN_KEY = 'local_auth_token';

/**
 * Facade di autenticazione.
 * In auth.mode=keycloak: usa Keycloak.js (comportamento originale).
 * In auth.mode=local: usa JWT in localStorage, nessuna connessione a Keycloak.
 */
@Injectable({ providedIn: 'root' })
export class KeycloakService {
  private keycloak!: Keycloak;
  private initPromise?: Promise<boolean>;
  private localMode: boolean;

  basePathKeycloak: string;
  realmKeycloak: string;
  clientKeycloak: string;

  constructor(
    @Inject(ENV) private env: any,
    private _envSrv: EnvironmentService,
    private router: Router,
    private currentUserContext: CurrentUserContextService
  ) {
    this.basePathKeycloak  = this._envSrv.basePathKeycloak;
    this.realmKeycloak     = this._envSrv.getTenant();
    this.clientKeycloak    = this._envSrv.clientKeycloak;
    this.localMode         = (env.AUTH_MODE || '').toLowerCase() === 'local';
  }

  // ---------- public API (stesso contratto di prima) ----------

  init(): Promise<boolean> {
    if (this.localMode) {
      // In local mode: non inizializzare Keycloak.
      // L'app inizia direttamente; se non c'è token, main.ts reindirizza a /auth.
      return this.isLoggedIn()
        ? this.loadApplicationIdentity().then(() => true)
        : Promise.resolve(false);
    }

    if (this.initPromise) return this.initPromise;

    if (!this.basePathKeycloak || !this.clientKeycloak) {
      console.error('Keycloak configuration missing', this.env);
      return Promise.reject(new Error('Missing Keycloak configuration'));
    }

    this.keycloak = new Keycloak({
      url:      this.basePathKeycloak,
      realm:    this.realmKeycloak,
      clientId: this.clientKeycloak,
    });

    this.initPromise = this.keycloak.init({
      onLoad: 'login-required',
      checkLoginIframe: false
    }).then(authenticated => {
      if (!sessionStorage.getItem('hasLoggedIn')) {
        sessionStorage.setItem('hasLoggedIn', 'true');
        window.location.href = '/client';
      }
      return this.loadApplicationIdentity().then(() => authenticated);
    });

    return this.initPromise;
  }

  async getValidToken(): Promise<string> {
    if (this.localMode) {
      const token = localStorage.getItem(LOCAL_TOKEN_KEY);
      if (!token || !this._isTokenValid(token)) {
        this.router.navigate(['/auth']);
        throw new Error('Non autenticato');
      }
      return token;
    }

    if (!this.keycloak) await this.init();

    if (this.keycloak.isTokenExpired()) {
      try {
        await this.keycloak.updateToken(30);
      } catch (error) {
        console.error('Token refresh failed', error);
        window.location.href = '/auth';
        throw error;
      }
    }
    return this.keycloak.token!;
  }

  getToken(): string | undefined {
    if (this.localMode) {
      return localStorage.getItem(LOCAL_TOKEN_KEY) ?? undefined;
    }
    return this.keycloak?.token;
  }

  logout(): void {
    this.currentUserContext.clear();
    if (this.localMode) {
      localStorage.removeItem(LOCAL_TOKEN_KEY);
      sessionStorage.removeItem('hasLoggedIn');
      this.router.navigate(['/auth']);
      return;
    }
    this.keycloak?.logout()
      .then(() => sessionStorage.removeItem('hasLoggedIn'))
      .catch(err => console.error('Errore logout', err));
  }

  isLoggedIn(): boolean {
    if (this.localMode) {
      const token = localStorage.getItem(LOCAL_TOKEN_KEY);
      return !!token && this._isTokenValid(token);
    }
    return !!this.keycloak?.token;
  }

  getUsername(): string | undefined {
    if (this.localMode) {
      const token = localStorage.getItem(LOCAL_TOKEN_KEY);
      if (!token) return undefined;
      try {
        return JSON.parse(atob(token.split('.')[1])).preferred_username;
      } catch { return undefined; }
    }
    return this.keycloak?.tokenParsed?.['preferred_username'];
  }

  getUserInfo() {
    if (this.localMode) {
      const token = localStorage.getItem(LOCAL_TOKEN_KEY);
      if (!token) return null;
      try {
        const p = JSON.parse(atob(token.split('.')[1]));
        // Derive given_name / family_name from JWT claims or split name
        const given_name  = p.given_name  || (p.name ? p.name.split(' ')[0] : '');
        const family_name = p.family_name || (p.name ? p.name.split(' ').slice(1).join(' ') : '');
        return {
          username:    p.preferred_username,
          email:       p.email,
          name:        p.name,
          given_name,
          family_name,
          roles:       p.roles || []
        };
      } catch { return null; }
    }
    if (this.keycloak?.tokenParsed) {
      return {
        username:    this.keycloak.tokenParsed.preferred_username,
        email:       this.keycloak.tokenParsed.email,
        name:        this.keycloak.tokenParsed.name,
        given_name:  this.keycloak.tokenParsed.given_name,
        family_name: this.keycloak.tokenParsed.family_name,
        roles:       this.keycloak.tokenParsed.realm_access?.roles || []
      };
    }
    return null;
  }

  isLocalMode(): boolean { return this.localMode; }

  /**
   * Carica l'identità dall'IDM dopo che il token è disponibile. Un errore di
   * lettura non interrompe il login: i widget mostrano un fallback esplicito.
   */
  async loadApplicationIdentity(): Promise<void> {
    await firstValueFrom(this.currentUserContext.refresh());
  }

  // ---------- helpers ----------

  private _isTokenValid(token: string): boolean {
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      return payload.exp * 1000 > Date.now();
    } catch { return false; }
  }
}
