import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetProfileComponent } from './widget-profile.component';

describe('WidgetProfileComponent', () => {
  let component: WidgetProfileComponent;
  let fixture: ComponentFixture<WidgetProfileComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetProfileComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetProfileComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
