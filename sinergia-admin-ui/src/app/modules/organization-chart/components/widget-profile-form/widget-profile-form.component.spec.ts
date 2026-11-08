import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetProfileFormComponent } from './widget-profile-form.component';

describe('WidgetProfileFormComponent', () => {
  let component: WidgetProfileFormComponent;
  let fixture: ComponentFixture<WidgetProfileFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetProfileFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetProfileFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
