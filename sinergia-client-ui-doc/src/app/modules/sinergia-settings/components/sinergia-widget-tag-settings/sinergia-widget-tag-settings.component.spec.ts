import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetTagSettingsComponent } from './sinergia-widget-tag-settings.component';
import {ZW_APP_LAUNCHER_DIALOG_CONFIG} from '../../../sinergia-client/config/config';
import {SinergiaWidgetAppLauncherComponent} from '../../../sinergia-client/components/sinergia-widget-app-launcher/sinergia-widget-app-launcher.component';
import {IEntity} from '../../../../models';
import {config} from 'rxjs';

describe('SinergiaWidgetTagSettingsComponent', () => {
  let component: SinergiaWidgetTagSettingsComponent;
  let fixture: ComponentFixture<SinergiaWidgetTagSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetTagSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetTagSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});

