import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetTagSettingsComponent } from './zoon-widget-tag-settings.component';
import {ZW_APP_LAUNCHER_DIALOG_CONFIG} from '../../../zoon-client/config/config';
import {ZoonWidgetAppLauncherComponent} from '../../../zoon-client/components/zoon-widget-app-launcher/zoon-widget-app-launcher.component';
import {IEntity} from '../../../../models';
import {config} from 'rxjs';

describe('ZoonWidgetTagSettingsComponent', () => {
  let component: ZoonWidgetTagSettingsComponent;
  let fixture: ComponentFixture<ZoonWidgetTagSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetTagSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetTagSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});

