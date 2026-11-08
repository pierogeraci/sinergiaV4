import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaLookupAdvancedSearchComponent } from './sinergia-lookup-advanced-search.component';

describe('SinergiaLookupAdvancedSearchComponent', () => {
  let component: SinergiaLookupAdvancedSearchComponent;
  let fixture: ComponentFixture<SinergiaLookupAdvancedSearchComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaLookupAdvancedSearchComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaLookupAdvancedSearchComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
