import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetGroupFormComponent } from './widget-group-form.component';

describe('WidgetGroupFormComponent', () => {
  let component: WidgetGroupFormComponent;
  let fixture: ComponentFixture<WidgetGroupFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetGroupFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetGroupFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
