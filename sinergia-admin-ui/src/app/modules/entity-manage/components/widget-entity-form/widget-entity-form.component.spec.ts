import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetEntityFormComponent } from './widget-entity-form.component';

describe('WidgetEntityFormComponent', () => {
  let component: WidgetEntityFormComponent;
  let fixture: ComponentFixture<WidgetEntityFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetEntityFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetEntityFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
