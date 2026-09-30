import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetFilterSearchComponent } from './widget-filter-search.component';

describe('WidgetFilterSearchComponent', () => {
  let component: WidgetFilterSearchComponent;
  let fixture: ComponentFixture<WidgetFilterSearchComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetFilterSearchComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetFilterSearchComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
