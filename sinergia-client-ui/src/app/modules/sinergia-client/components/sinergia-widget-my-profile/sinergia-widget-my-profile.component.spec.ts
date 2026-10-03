import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetMyProfileComponent } from './sinergia-widget-my-profile.component';

describe('SinergiaWidgetMyProfileComponent', () => {
  let component: SinergiaWidgetMyProfileComponent;
  let fixture: ComponentFixture<SinergiaWidgetMyProfileComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetMyProfileComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetMyProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
