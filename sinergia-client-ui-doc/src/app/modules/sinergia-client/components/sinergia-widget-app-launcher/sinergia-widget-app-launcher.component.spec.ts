import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetAppLauncherComponent } from './sinergia-widget-app-launcher.component';

describe('SinergiaWidgetAppLauncherComponent', () => {
  let component: SinergiaWidgetAppLauncherComponent;
  let fixture: ComponentFixture<SinergiaWidgetAppLauncherComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetAppLauncherComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetAppLauncherComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
