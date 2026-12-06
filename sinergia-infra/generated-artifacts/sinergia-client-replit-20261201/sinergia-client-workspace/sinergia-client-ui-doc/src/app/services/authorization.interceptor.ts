import {Injectable} from '@angular/core';
import {
    HttpEvent,
    HttpHandler,
    HttpInterceptor,
    HttpRequest
} from '@angular/common/http';
import {Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {Observable, throwError} from 'rxjs';
import {catchError} from 'rxjs/operators';

// services
import {SinergiaStoreService} from './sinergia-store.service';
import {SinergiaSessionStorageService} from './sinergia-session-storage.service';
import {SinergiaCheckViewSpinnerFullPageService} from './sinergia-check-view-spinner-full-page.service';
import {SinergiaService} from './sinergia.service';

// settings
import {AUTH_LOGIN_ENDPOINT, AUTH_LOGIN_PATH} from "../config/config";

@Injectable({providedIn: 'root'})
export class AuthorizationInterceptor implements HttpInterceptor {
    /**
     * Contructor auth interceptor
     * @param _zStoreSrv
     * @param _sinergiaSrv
     * @param zSessionStorageSrv
     * @param router
     * @param _zCheckViewSpinner
     * @param dialogRef
     */
    constructor(
        private _zStoreSrv: SinergiaStoreService,
        private _sinergiaSrv: SinergiaService,
        private zSessionStorageSrv: SinergiaSessionStorageService,
        private router: Router,
        private _zCheckViewSpinner: SinergiaCheckViewSpinnerFullPageService,
        private dialogRef: MatDialog
    ) {
    }

    /**
     * Append Authorization, KeySession and domain headers to backend requests
     * Skips Keycloak requests
     */
    private updateHeader(request: HttpRequest<any>): HttpRequest<any> {
        const token = this._zStoreSrv.getAuth('access_token') as string | undefined;
        const keySession = this._zStoreSrv.getAuth('keySession') as string | undefined;
        const domainUrl = this._sinergiaSrv.generateDomainUrl();

        let headers = request.headers;

        if (token) headers = headers.append('Authorization', token);
        if (!!keySession) {
            // add key Session to header parameter
            headers = headers.append('KeySession', (keySession as string));
        }

        if (!!domainUrl) {
            headers = headers.append('domainUrl', (domainUrl as string));
        }

        return request.clone({headers});
    }

    /**
     * Login request: it authenticates the user, it does not consume an existing session.
     * A 401 here means wrong credentials and is handled by the login form.
     */
    private isLoginRequest(request: HttpRequest<any>): boolean {
        return !!request.url && request.url.includes(AUTH_LOGIN_ENDPOINT);
    }

    intercept(request: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
        const accessToken = this._zStoreSrv.getAuth('access_token');

        // Login attempt → no token, no session cleanup on 401 (wrong credentials)
        if (this.isLoginRequest(request)) return next.handle(request);

        // No token → send request as is
        if (!accessToken) return next.handle(request);

        // Backend request with access token
        const updatedRequest = this.updateHeader(request);
        return next.handle(updatedRequest).pipe(
            catchError(error => {
                if (error?.status === 401) {
                    // Token scaduto o invalido → logout diretto
                    this.handleAuthError();
                }
                return throwError(() => error);
            })
        );
    }

    /**
     * Handle authentication errors: logout, clear storage, stop spinner
     */
    private handleAuthError(): void {
        this.zSessionStorageSrv.deleteSessionStorage();
        this._zStoreSrv.initStoreKeepKeySession();
        this.dialogRef.closeAll();
        this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
        this.router.navigate([AUTH_LOGIN_PATH]);
    }
}