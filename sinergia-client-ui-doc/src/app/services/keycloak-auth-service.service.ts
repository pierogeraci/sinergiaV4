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
        const storedToken = this._zStoreSrv.getAuth('access_token');
        try {
            const token = String(storedToken || '').replace(/^Bearer\s+/i, '');
            const encodedPayload = token.split('.')[1];
            if (!encodedPayload) {
                return null;
            }
            const normalizedPayload = encodedPayload
                .replace(/-/g, '+')
                .replace(/_/g, '/')
                .padEnd(Math.ceil(encodedPayload.length / 4) * 4, '=');
            const payload = JSON.parse(atob(normalizedPayload));
            return payload.preferred_username || null;
        } catch {
            return null;
        }
    }
}
