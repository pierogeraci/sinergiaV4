import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetUserFormComponent } from './widget-user-form.component';

describe('WidgetUserFormComponent', () => {
  let component: WidgetUserFormComponent;
  let fixture: ComponentFixture<WidgetUserFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetUserFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetUserFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
