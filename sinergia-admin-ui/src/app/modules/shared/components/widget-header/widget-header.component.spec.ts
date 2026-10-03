import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { WidgetHeaderComponent } from './widget-header.component';
import { CurrentUserContextService } from '../../services/current-user-context.service';

describe('WidgetHeaderComponent', () => {
  let component: WidgetHeaderComponent;
  let fixture: ComponentFixture<WidgetHeaderComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetHeaderComponent],
      providers: [
        provideRouter([]),
        { provide: MatDialog, useValue: { open: () => {} } },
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
            })
          }
        }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetHeaderComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
