import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, catchError, map, of, tap } from 'rxjs';

import { EnvironmentService } from './environment.service';

export interface ApplicationProfile {
  id: string | null;
  name: string | null;
  label: string | null;
  roleName: string | null;
  current: boolean;
}

export interface ApplicationUser {
  id: string | null;
  firstName: string | null;
  lastName: string | null;
  email: string | null;
}

export interface CurrentUserContext {
  user: ApplicationUser | null;
  activeProfile: ApplicationProfile | null;
  defaultProfile: ApplicationProfile | null;
  profiles: ApplicationProfile[];
  loaded: boolean;
  unavailable: boolean;
}

const EMPTY_CONTEXT: CurrentUserContext = {
  user: null,
  activeProfile: null,
  defaultProfile: null,
  profiles: [],
  loaded: false,
  unavailable: false
};

/**
 * Stato applicativo dell'utente autenticato. Il backend risolve anagrafica e
 * profili dall'IDM: il browser non usa mai i claim JWT per visualizzarli.
 */
@Injectable({ providedIn: 'root' })
export class CurrentUserContextService {
  private readonly endpoint: string;
  private readonly contextSubject = new BehaviorSubject<CurrentUserContext>(EMPTY_CONTEXT);

  readonly context$: Observable<CurrentUserContext> = this.contextSubject.asObservable();

  constructor(
    private readonly http: HttpClient,
    environment: EnvironmentService
  ) {
    this.endpoint = `${environment.basePath}api/users/current`;
  }

  get snapshot(): CurrentUserContext {
    return this.contextSubject.value;
  }

  refresh(): Observable<CurrentUserContext> {
    return this.http.get<CurrentUserContext>(this.endpoint).pipe(
      map(context => this.normalize(context)),
      catchError(() => of({
        ...EMPTY_CONTEXT,
        loaded: true,
        unavailable: true
      })),
      tap(context => this.contextSubject.next(context))
    );
  }

  selectProfile(profileId: string): Observable<CurrentUserContext> {
    return this.http.put<CurrentUserContext>(`${this.endpoint}/profile/${encodeURIComponent(profileId)}`, null).pipe(
      map(context => this.normalize(context)),
      tap(context => this.contextSubject.next(context))
    );
  }

  clear(): void {
    this.contextSubject.next(EMPTY_CONTEXT);
  }

  private normalize(context: CurrentUserContext): CurrentUserContext {
    const profiles = Array.isArray(context?.profiles) ? context.profiles : [];
    const activeProfile = context?.activeProfile
      ?? profiles.find(profile => profile?.current) ?? null;
    return {
      user: context?.user ?? null,
      activeProfile,
      defaultProfile: context?.defaultProfile ?? null,
      profiles,
      loaded: true,
      unavailable: false
    };
  }
}