import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetProfileComponent } from './sinergia-widget-profile.component';

describe('SinergiaWidgetProfileComponent', () => {
  let component: SinergiaWidgetProfileComponent;
  let fixture: ComponentFixture<SinergiaWidgetProfileComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetProfileComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
