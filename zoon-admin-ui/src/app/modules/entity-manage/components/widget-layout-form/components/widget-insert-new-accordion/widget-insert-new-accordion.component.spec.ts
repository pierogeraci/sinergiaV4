import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetInsertNewAccordionComponent } from './widget-insert-new-accordion.component';

describe('WidgetInsertNewAccordionComponent', () => {
  let component: WidgetInsertNewAccordionComponent;
  let fixture: ComponentFixture<WidgetInsertNewAccordionComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetInsertNewAccordionComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetInsertNewAccordionComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
