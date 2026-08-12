import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetSecondHeaderComponent } from './widget-second-header.component';

describe('WidgetSecondHeaderComponent', () => {
  let component: WidgetSecondHeaderComponent;
  let fixture: ComponentFixture<WidgetSecondHeaderComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetSecondHeaderComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetSecondHeaderComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
