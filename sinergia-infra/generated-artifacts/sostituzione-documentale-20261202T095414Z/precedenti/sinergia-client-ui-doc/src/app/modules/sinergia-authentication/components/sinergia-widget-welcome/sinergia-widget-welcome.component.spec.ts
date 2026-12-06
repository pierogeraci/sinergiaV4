import {async, ComponentFixture, TestBed} from '@angular/core/testing';

import {SinergiaWidgetWelcomeComponent} from './sinergia-widget-welcome.component';


describe('SinergiaWidgetWelcomeComponent', () => {
  let component: SinergiaWidgetWelcomeComponent;
  let fixture: ComponentFixture<SinergiaWidgetWelcomeComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetWelcomeComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetWelcomeComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
