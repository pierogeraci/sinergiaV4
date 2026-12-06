import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaFiltersComponent } from './sinergia-filters.component';

describe('SinergiaFiltersComponent', () => {
  let component: SinergiaFiltersComponent;
  let fixture: ComponentFixture<SinergiaFiltersComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaFiltersComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaFiltersComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
