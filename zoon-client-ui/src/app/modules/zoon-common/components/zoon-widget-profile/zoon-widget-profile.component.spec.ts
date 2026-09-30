import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetProfileComponent } from './zoon-widget-profile.component';

describe('ZoonWidgetProfileComponent', () => {
  let component: ZoonWidgetProfileComponent;
  let fixture: ComponentFixture<ZoonWidgetProfileComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetProfileComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
