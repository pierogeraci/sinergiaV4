import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetNewsComponent } from './sinergia-widget-news.component';

describe('SinergiaWidgetNewsComponent', () => {
  let component: SinergiaWidgetNewsComponent;
  let fixture: ComponentFixture<SinergiaWidgetNewsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetNewsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetNewsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
