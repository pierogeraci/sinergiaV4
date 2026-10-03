import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetContentsFormComponent } from './widget-contents-form.component';

describe('WidgetContentsFormComponent', () => {
  let component: WidgetContentsFormComponent;
  let fixture: ComponentFixture<WidgetContentsFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetContentsFormComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetContentsFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
