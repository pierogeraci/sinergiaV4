import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {ZoonWidgetLoginComponent} from './zoon-widget-login.component';


describe('ZoonWidgetLoginComponent', () => {
  let component: ZoonWidgetLoginComponent;
  let fixture: ComponentFixture<ZoonWidgetLoginComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetLoginComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetLoginComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
