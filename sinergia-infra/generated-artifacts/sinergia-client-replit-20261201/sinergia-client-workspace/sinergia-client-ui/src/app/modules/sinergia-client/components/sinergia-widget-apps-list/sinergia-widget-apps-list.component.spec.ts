import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetAppsListComponent } from './sinergia-widget-apps-list.component';

describe('SinergiaWidgetAppsListComponent', () => {
  let component: SinergiaWidgetAppsListComponent;
  let fixture: ComponentFixture<SinergiaWidgetAppsListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetAppsListComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetAppsListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
