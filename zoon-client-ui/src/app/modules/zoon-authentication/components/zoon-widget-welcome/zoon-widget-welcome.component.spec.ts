import {async, ComponentFixture, TestBed} from '@angular/core/testing';

import {ZoonWidgetWelcomeComponent} from './zoon-widget-welcome.component';


describe('ZoonWidgetWelcomeComponent', () => {
  let component: ZoonWidgetWelcomeComponent;
  let fixture: ComponentFixture<ZoonWidgetWelcomeComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetWelcomeComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetWelcomeComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
