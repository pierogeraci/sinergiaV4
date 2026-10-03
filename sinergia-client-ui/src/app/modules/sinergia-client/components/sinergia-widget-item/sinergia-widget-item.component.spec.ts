import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetItemComponent } from './sinergia-widget-item.component';

describe('SinergiaWidgetItemComponent', () => {
  let component: SinergiaWidgetItemComponent;
  let fixture: ComponentFixture<SinergiaWidgetItemComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetItemComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetItemComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
