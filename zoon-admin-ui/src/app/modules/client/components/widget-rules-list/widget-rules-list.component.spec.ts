import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetRulesComponent } from './widget-rules-list.component';

describe('WidgetRulesComponent', () => {
  let component: WidgetRulesComponent;
  let fixture: ComponentFixture<WidgetRulesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetRulesComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetRulesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
