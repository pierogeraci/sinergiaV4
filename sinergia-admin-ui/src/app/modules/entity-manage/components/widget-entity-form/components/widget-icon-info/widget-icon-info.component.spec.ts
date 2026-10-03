import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetIconInfoComponent } from './widget-icon-info.component';

describe('WidgetIconInfoComponent', () => {
  let component: WidgetIconInfoComponent;
  let fixture: ComponentFixture<WidgetIconInfoComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetIconInfoComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetIconInfoComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
