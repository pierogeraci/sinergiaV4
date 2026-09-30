import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonAutocompleteComponent } from './zoon-autocomplete.component';

describe('ZoonAutocompleteComponent', () => {
  let component: ZoonAutocompleteComponent;
  let fixture: ComponentFixture<ZoonAutocompleteComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonAutocompleteComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonAutocompleteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
