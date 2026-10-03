import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaLookupExtendedComponent } from './sinergia-lookup-extended.component';

describe('SinergiaLookupExtendedComponent', () => {
  let component: SinergiaLookupExtendedComponent;
  let fixture: ComponentFixture<SinergiaLookupExtendedComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaLookupExtendedComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaLookupExtendedComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
