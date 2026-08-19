import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { WidgetProfileComponent } from './widget-profile.component';
import { KeycloakService } from '../../services/keycloak.service';
import { CurrentUserContextService } from '../../services/current-user-context.service';

describe('WidgetProfileComponent', () => {
  let component: WidgetProfileComponent;
  let fixture: ComponentFixture<WidgetProfileComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetProfileComponent],
      providers: [
        { provide: KeycloakService, useValue: { logout: () => {} } },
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
            selectProfile: () => of({})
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
});
