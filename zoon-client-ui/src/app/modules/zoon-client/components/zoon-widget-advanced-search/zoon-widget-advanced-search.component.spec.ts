import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetAdvancedSearchComponent } from './zoon-widget-advanced-search.component';

describe('ZoonWidgetAdvancedSearchComponent', () => {
  let component: ZoonWidgetAdvancedSearchComponent;
  let fixture: ComponentFixture<ZoonWidgetAdvancedSearchComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetAdvancedSearchComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetAdvancedSearchComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
