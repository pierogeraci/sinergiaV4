import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetChangeProfileComponent } from './sinergia-widget-change-profile.component';

describe('SinergiaWidgetChangeProfileComponent', () => {
  let component: SinergiaWidgetChangeProfileComponent;
  let fixture: ComponentFixture<SinergiaWidgetChangeProfileComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetChangeProfileComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetChangeProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
