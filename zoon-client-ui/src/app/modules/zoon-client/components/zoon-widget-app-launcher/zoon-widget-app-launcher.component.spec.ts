import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetAppLauncherComponent } from './zoon-widget-app-launcher.component';

describe('ZoonWidgetAppLauncherComponent', () => {
  let component: ZoonWidgetAppLauncherComponent;
  let fixture: ComponentFixture<ZoonWidgetAppLauncherComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetAppLauncherComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetAppLauncherComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
