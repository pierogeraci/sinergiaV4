import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaSettingsComponent } from './sinergia-settings.component';

describe('SinergiaSettingsComponent', () => {
  let component: SinergiaSettingsComponent;
  let fixture: ComponentFixture<SinergiaSettingsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaSettingsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaSettingsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
