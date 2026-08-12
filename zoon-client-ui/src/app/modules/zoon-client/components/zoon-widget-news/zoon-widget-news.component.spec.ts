import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetNewsComponent } from './zoon-widget-news.component';

describe('ZoonWidgetNewsComponent', () => {
  let component: ZoonWidgetNewsComponent;
  let fixture: ComponentFixture<ZoonWidgetNewsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetNewsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetNewsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
