import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetApplicationRolesListComponent } from './widget-application-roles-list.component';

describe('WidgetApplicationRolesListComponent', () => {
  let component: WidgetApplicationRolesListComponent;
  let fixture: ComponentFixture<WidgetApplicationRolesListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetApplicationRolesListComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetApplicationRolesListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
