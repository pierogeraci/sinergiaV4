import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonFiltersComponent } from './zoon-filters.component';

describe('ZoonFiltersComponent', () => {
  let component: ZoonFiltersComponent;
  let fixture: ComponentFixture<ZoonFiltersComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonFiltersComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonFiltersComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
