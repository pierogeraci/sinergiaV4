import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetMainMenuComponent } from './widget-main-menu.component';

describe('WidgetMainMenuComponent', () => {
  let component: WidgetMainMenuComponent;
  let fixture: ComponentFixture<WidgetMainMenuComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetMainMenuComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetMainMenuComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
