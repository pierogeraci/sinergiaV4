import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetGeneralSettingsComponent } from './zoon-widget-general-settings.component';

describe('ZoonWidgetGeneralSettingsComponent', () => {
  let component: ZoonWidgetGeneralSettingsComponent;
  let fixture: ComponentFixture<ZoonWidgetGeneralSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetGeneralSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetGeneralSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
