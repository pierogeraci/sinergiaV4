import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonLookupAdvancedSearchComponent } from './zoon-lookup-advanced-search.component';

describe('ZoonLookupAdvancedSearchComponent', () => {
  let component: ZoonLookupAdvancedSearchComponent;
  let fixture: ComponentFixture<ZoonLookupAdvancedSearchComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonLookupAdvancedSearchComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonLookupAdvancedSearchComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
