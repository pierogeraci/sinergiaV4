import { Inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ENV } from '../../../../main';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { CurrentUserContextService } from './current-user-context.service';

const TOKEN_KEY = 'local_auth_token';

export interface LocalLoginResponse {
  accessToken: string;
  success: boolean;
  message?: string;
}

/**
 * Servizio di autenticazione locale (auth.mode=local).
 * Sostituisce KeycloakService per login/logout/token quando AUTH_MODE=local.
 * Il token JWT viene salvato in localStorage.
 */
@Injectable({ providedIn: 'root' })
export class LocalAuthService {

  private basePath: string;

  constructor(
    @Inject(ENV) private env: any,
    private http: HttpClient,
    private router: Router,
    private currentUserContext: CurrentUserContextService
  ) {
    this.basePath = env.BASE_PATH_BE || '';
    if (this.basePath.endsWith('/')) {
      this.basePath = this.basePath.slice(0, -1);
    }
  }

  /** Esegue il login: chiama /public/local-auth/login su sinergia-engine */
  async login(username: string, password: string, realm: string = 'master'): Promise<boolean> {
    try {
      const resp = await firstValueFrom(
        this.http.post<LocalLoginResponse>(
          `${this.basePath}/public/local-auth/login`,
          { username, password, realm }
        )
      );
      if (resp.success && resp.accessToken) {
        localStorage.setItem(TOKEN_KEY, resp.accessToken);
        sessionStorage.setItem('hasLoggedIn', 'true');
        await firstValueFrom(this.currentUserContext.refresh());
        return true;
      }
      return false;
    } catch (err: any) {
      console.error('[LocalAuth] Login failed', err);
      return false;
    }
  }

  /** Restituisce il token JWT corrente o null se non loggato */
  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  /** True se c'è un token valido in localStorage */
  isLoggedIn(): boolean {
    const token = this.getToken();
    if (!token) return false;
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      return payload.exp * 1000 > Date.now();
    } catch {
      return false;
    }
  }

  /** Cancella il token e reindirizza al form di login */
  logout(): void {
    this.currentUserContext.clear();
    localStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem('hasLoggedIn');
    this.router.navigate(['/auth']);
  }

  /** Restituisce il token come Promise (compatibile con authorizationInterceptor) */
  async getValidToken(): Promise<string> {
    const token = this.getToken();
    if (!token || !this.isLoggedIn()) {
      this.router.navigate(['/auth']);
      throw new Error('Non autenticato');
    }
    return token;
  }

  getUsername(): string | undefined {
    const token = this.getToken();
    if (!token) return undefined;
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      return payload.preferred_username;
    } catch {
      return undefined;
    }
  }
}
