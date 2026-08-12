import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetPermissionsFormComponent } from './widget-permissions-form.component';

describe('WidgetPermissionsFormComponent', () => {
  let component: WidgetPermissionsFormComponent;
  let fixture: ComponentFixture<WidgetPermissionsFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetPermissionsFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetPermissionsFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
