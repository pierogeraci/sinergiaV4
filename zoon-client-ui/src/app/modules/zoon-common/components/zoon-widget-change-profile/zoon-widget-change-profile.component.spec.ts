import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetChangeProfileComponent } from './zoon-widget-change-profile.component';

describe('ZoonWidgetChangeProfileComponent', () => {
  let component: ZoonWidgetChangeProfileComponent;
  let fixture: ComponentFixture<ZoonWidgetChangeProfileComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetChangeProfileComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetChangeProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
