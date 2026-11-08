import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaLookupComponent } from './sinergia-lookup.component';

describe('SinergiaLookupComponent', () => {
  let component: SinergiaLookupComponent;
  let fixture: ComponentFixture<SinergiaLookupComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaLookupComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaLookupComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
