import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetGeneralSettingsComponent } from './sinergia-widget-general-settings.component';

describe('SinergiaWidgetGeneralSettingsComponent', () => {
  let component: SinergiaWidgetGeneralSettingsComponent;
  let fixture: ComponentFixture<SinergiaWidgetGeneralSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetGeneralSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetGeneralSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
