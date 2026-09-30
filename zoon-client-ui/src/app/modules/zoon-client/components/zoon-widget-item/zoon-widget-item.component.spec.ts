import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetItemComponent } from './zoon-widget-item.component';

describe('ZoonWidgetItemComponent', () => {
  let component: ZoonWidgetItemComponent;
  let fixture: ComponentFixture<ZoonWidgetItemComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetItemComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetItemComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
