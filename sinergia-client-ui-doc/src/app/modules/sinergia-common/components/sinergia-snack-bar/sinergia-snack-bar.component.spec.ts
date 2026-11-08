import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaSnackBarComponent } from './sinergia-snack-bar.component';

describe('SinergiaSnackBarComponent', () => {
  let component: SinergiaSnackBarComponent;
  let fixture: ComponentFixture<SinergiaSnackBarComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaSnackBarComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaSnackBarComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
