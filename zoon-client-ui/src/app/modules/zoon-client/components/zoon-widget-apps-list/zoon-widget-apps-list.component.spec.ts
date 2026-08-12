import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetAppsListComponent } from './zoon-widget-apps-list.component';

describe('ZoonWidgetAppsListComponent', () => {
  let component: ZoonWidgetAppsListComponent;
  let fixture: ComponentFixture<ZoonWidgetAppsListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetAppsListComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetAppsListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
