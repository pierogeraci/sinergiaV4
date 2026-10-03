import { inject, Injectable } from '@angular/core';
import {ENV} from '../../../../main';


// Service to expose environment configuration across the app
@Injectable({ providedIn: 'root' })

export class EnvironmentService {
  private readonly env = inject(ENV);

  /**
   * Get Base path for Be
   */
  get basePath(): string {
    const path = this.env.BASE_PATH_BE ?? '';
    // Garantisce sempre il '/' finale così le path-service possono concatenare
    // direttamente 'api/...' senza preoccuparsi del separatore.
    // Se path è vuoto (ng serve con proxy), lascia '' per non creare '/api/...' assoluto.
    if (!path) return '';
    return path.endsWith('/') ? path : path + '/';
  }

  /**
   * Get Base path for Keycloak
   */
  get basePathKeycloak(): string {
    return this.env.BASE_PATH_KEYCLOAK ?? '';
  }

  /**
   * Get client for keycloak
   */
  get clientKeycloak(): string {
    return this.env.CLIENT_KEYCLOAK ?? '';
  }

  /**
   * Get tenant/ realm
   * @return {string}
   */
  getTenant(): string{
    // Se REALM_KEYCLOAK è configurato esplicitamente, ha la precedenza
    // sulla derivazione dal hostname (utile in locale/sviluppo).
    if (this.env.REALM_KEYCLOAK) return this.env.REALM_KEYCLOAK;
    let hostname = window.location.hostname;
    if(hostname === 'localhost') hostname = 't1-sinergia-admin';
    const firstPart = hostname.split('.')[0]; // "t1-blabla"
    return firstPart.split('-')[0]; // "t1"
  }
}
