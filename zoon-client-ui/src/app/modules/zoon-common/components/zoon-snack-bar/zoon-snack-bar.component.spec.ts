import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonSnackBarComponent } from './zoon-snack-bar.component';

describe('ZoonSnackBarComponent', () => {
  let component: ZoonSnackBarComponent;
  let fixture: ComponentFixture<ZoonSnackBarComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonSnackBarComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonSnackBarComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
