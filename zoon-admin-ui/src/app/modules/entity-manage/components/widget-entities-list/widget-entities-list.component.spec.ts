import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetEntitiesListComponent } from './widget-entities-list.component';

describe('WidgetEntitiesListComponent', () => {
  let component: WidgetEntitiesListComponent;
  let fixture: ComponentFixture<WidgetEntitiesListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetEntitiesListComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetEntitiesListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
