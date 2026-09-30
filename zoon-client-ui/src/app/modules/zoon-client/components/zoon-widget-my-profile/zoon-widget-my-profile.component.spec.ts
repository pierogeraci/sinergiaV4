import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetMyProfileComponent } from './zoon-widget-my-profile.component';

describe('ZoonWidgetMyProfileComponent', () => {
  let component: ZoonWidgetMyProfileComponent;
  let fixture: ComponentFixture<ZoonWidgetMyProfileComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetMyProfileComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetMyProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
