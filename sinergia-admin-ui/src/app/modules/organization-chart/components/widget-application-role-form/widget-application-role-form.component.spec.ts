import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetApplicationRoleFormComponent } from './widget-application-role-form.component';

describe('WidgetApplicationRoleFormComponent', () => {
  let component: WidgetApplicationRoleFormComponent;
  let fixture: ComponentFixture<WidgetApplicationRoleFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetApplicationRoleFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetApplicationRoleFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
