import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetAppsListComponent } from './widget-apps-list.component';

describe('WidgetAppsListComponent', () => {
  let component: WidgetAppsListComponent;
  let fixture: ComponentFixture<WidgetAppsListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetAppsListComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetAppsListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
