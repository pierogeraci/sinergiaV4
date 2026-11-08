import { Injectable } from '@angular/core';

// services
import { SinergiaStoreService } from './sinergia-store.service';


export interface TokenResponse {
    access_token: string;
    refresh_token?: string;
    token_type?: string;
    scope?: string;
}

@Injectable({ providedIn: 'root' })
export class KeycloakAuthService {

    /**
     * constructor keycloak service
     * @param {SinergiaStoreService} _zStoreSrv
     */
    constructor(private _zStoreSrv: SinergiaStoreService) {}

    /**
     * Extract the username (preferred_username) from a JWT access token
     * @returns username or null if invalid
     */
    getUsernameFromToken(): string | null {
        const token = this._zStoreSrv.getAuth('access_token');
        try {
            const payload = JSON.parse(atob(token.split('.')[1]));
            return payload.preferred_username || null;
        } catch (err) {
            console.error('Invalid JWT while extracting username', err);
            return null;
        }
    }
}
