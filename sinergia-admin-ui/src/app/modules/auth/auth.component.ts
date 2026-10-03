import { Component, Inject, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { ENV } from '../../../main';
import { KeycloakService } from '../shared/services/keycloak.service';
import { firstValueFrom } from 'rxjs';

const LOCAL_TOKEN_KEY = 'local_auth_token';

@Component({
  selector: 'app-auth',
  standalone: false,
  templateUrl: './auth.component.html',
  styleUrl: './auth.component.scss'
})
export class AuthComponent implements OnInit {
  username  = '';
  password  = '';
  realm     = 'master';
  loading   = false;
  errorMsg  = '';

  private basePath: string;

  constructor(
    @Inject(ENV) private env: any,
    private router: Router,
    private http: HttpClient,
    private keycloakService: KeycloakService
  ) {
    let base = env.BASE_PATH_BE || '';
    if (base.endsWith('/')) base = base.slice(0, -1);
    this.basePath = base;
  }

  ngOnInit(): void {
    if (this.keycloakService.isLoggedIn()) {
      this.router.navigate(['/client']);
    }
  }

  async onLogin(): Promise<void> {
    if (!this.username || !this.password) {
      this.errorMsg = 'Inserire username e password.';
      return;
    }
    this.loading  = true;
    this.errorMsg = '';
    try {
      const resp: any = await firstValueFrom(
        this.http.post(`${this.basePath}/public/local-auth/login`, {
          username: this.username,
          password: this.password,
          realm:    this.realm
        })
      );
      if (resp?.success && resp?.accessToken) {
        localStorage.setItem(LOCAL_TOKEN_KEY, resp.accessToken);
        sessionStorage.setItem('hasLoggedIn', 'true');
        await this.keycloakService.loadApplicationIdentity();
        this.router.navigate(['/client']);
      } else {
        this.errorMsg = resp?.message || 'Credenziali non valide.';
      }
    } catch (err: any) {
      const msg = err?.error?.message || err?.message || 'Errore di connessione.';
      this.errorMsg = msg;
    } finally {
      this.loading = false;
    }
  }
}
