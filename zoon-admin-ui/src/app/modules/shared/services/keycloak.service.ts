import { Inject, Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { ENV } from '../../../../main';

// services
import {EnvironmentService} from './environment.service';

@Injectable({
  providedIn: 'root'
})
export class KeycloakService {
  private keycloak!: Keycloak;
  private initPromise?: Promise<boolean>; // store init promise
  basePathKeycloak: string;
  realmKeycloak: string;
  clientKeycloak: string;

  /**
   * Keycloack service
   * @param env
   * @param {EnvironmentService} _envSrv
   */
  constructor(@Inject(ENV) private env: any,
              private _envSrv: EnvironmentService) {
    // Initialize configuration from ENV token
    this.basePathKeycloak = this._envSrv.basePathKeycloak;
    this.realmKeycloak = this._envSrv.getTenant();
    this.clientKeycloak = this._envSrv.clientKeycloak;
  }

  /**
   * Initialize Keycloak and handle post-login redirect
   */
  init(): Promise<boolean> {
    // If init already started, return the existing promise
    if (this.initPromise) {
      return this.initPromise;
    }

    // Check required configuration
    if (!this.basePathKeycloak || !this.clientKeycloak) {
      console.error('Keycloak configuration missing in ENV token', this.env);
      return Promise.reject(new Error('Missing Keycloak configuration'));
    }

    // Create Keycloak instance
    this.keycloak = new Keycloak({
      url: this.basePathKeycloak,
      realm:     this.realmKeycloak,
      clientId: this.clientKeycloak,
    });

    // Initialize Keycloak and store promise
    this.initPromise = this.keycloak.init({
      onLoad: 'login-required',
      checkLoginIframe: false
    }).then(authenticated => {
      // Store login flag and redirect once
      if (!sessionStorage.getItem('hasLoggedIn')) {
        sessionStorage.setItem('hasLoggedIn', 'true');
        window.location.href = '/client';
      }
      return authenticated;
    });

    return this.initPromise;
  }

  /**
   * Get current token, wait for Keycloak initialization
   */
  async getValidToken(): Promise<string> {
    // Wait until Keycloak is initialized
    if (!this.keycloak) {
      await this.init();
    }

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
    return this.keycloak?.token;
  }

  /**
   * Logout
   */
  logout(): void {
    this.keycloak.logout()
      .then(() => {
        // Success logout
        sessionStorage.removeItem('hasLoggedIn');
      })
      .catch(err => {
        console.error("Errore durante il logout", err);
        // todo cosa fare?
      });
  }

  getUsername(): string | undefined {
    return this.keycloak?.tokenParsed?.['preferred_username'];
  }

  isLoggedIn(): boolean {
    return !!this.keycloak?.token;
  }

  getUserInfo() {
    if (this.keycloak && this.keycloak.tokenParsed) {
      return {
        username: this.keycloak.tokenParsed.preferred_username,
        email: this.keycloak.tokenParsed.email,
        name: this.keycloak.tokenParsed.name,
        given_name: this.keycloak.tokenParsed.given_name,
        family_name: this.keycloak.tokenParsed.family_name,
        roles: this.keycloak.tokenParsed.realm_access?.roles || []
      };
    }
    return null;
  }
}
