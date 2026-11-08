import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaAutocompleteComponent } from './sinergia-autocomplete.component';

describe('SinergiaAutocompleteComponent', () => {
  let component: SinergiaAutocompleteComponent;
  let fixture: ComponentFixture<SinergiaAutocompleteComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaAutocompleteComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaAutocompleteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
