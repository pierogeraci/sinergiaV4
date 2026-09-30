import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetRoleFormComponent } from './widget-role-form.component';

describe('WidgetRoleFormComponent', () => {
  let component: WidgetRoleFormComponent;
  let fixture: ComponentFixture<WidgetRoleFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetRoleFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetRoleFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
