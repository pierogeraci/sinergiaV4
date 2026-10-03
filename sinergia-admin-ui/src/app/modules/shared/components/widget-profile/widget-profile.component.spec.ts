import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatDialogRef } from '@angular/material/dialog';
import { TranslateModule } from '@ngx-translate/core';
import { of, Subject } from 'rxjs';

import { WidgetProfileComponent } from './widget-profile.component';
import { KeycloakService } from '../../services/keycloak.service';
import { CurrentUserContextService } from '../../services/current-user-context.service';

describe('WidgetProfileComponent', () => {
  let component: WidgetProfileComponent;
  let fixture: ComponentFixture<WidgetProfileComponent>;
  let dialogRef: jasmine.SpyObj<MatDialogRef<WidgetProfileComponent>>;
  let keycloak: jasmine.SpyObj<KeycloakService>;
  let closed$: Subject<void>;

  beforeEach(async () => {
    closed$ = new Subject<void>();
    dialogRef = jasmine.createSpyObj('MatDialogRef', ['close', 'afterClosed']);
    dialogRef.afterClosed.and.returnValue(closed$.asObservable());
    keycloak = jasmine.createSpyObj('KeycloakService', ['logout']);

    await TestBed.configureTestingModule({
      imports: [WidgetProfileComponent, TranslateModule.forRoot()],
      providers: [
        { provide: KeycloakService, useValue: keycloak },
        { provide: MatDialogRef, useValue: dialogRef },
        {
          provide: CurrentUserContextService,
          useValue: {
            context$: of({
              user: null,
              activeProfile: null,
              defaultProfile: null,
              profiles: [],
              loaded: true,
              unavailable: false
            }),
            selectProfile: () => of({}),
            refresh: () => of({})
          }
        }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('closes the profile dialog before clearing the session on logout', () => {
    component.doLogout();

    expect(dialogRef.close).toHaveBeenCalledTimes(1);
    expect(keycloak.logout).not.toHaveBeenCalled();

    closed$.next();
    closed$.complete();

    expect(keycloak.logout).toHaveBeenCalledTimes(1);
  });
});
