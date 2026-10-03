import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetLayoutFormComponent } from './widget-layout-form.component';

describe('WidgetLayoutFormComponent', () => {
  let component: WidgetLayoutFormComponent;
  let fixture: ComponentFixture<WidgetLayoutFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetLayoutFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetLayoutFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
