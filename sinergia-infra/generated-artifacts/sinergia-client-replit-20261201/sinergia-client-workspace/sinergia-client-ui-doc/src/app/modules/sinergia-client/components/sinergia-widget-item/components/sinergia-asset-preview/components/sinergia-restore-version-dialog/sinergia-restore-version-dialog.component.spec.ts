import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaRestoreVersionDialogComponent } from './sinergia-restore-version-dialog.component';

describe('SinergiaRestoreVersionDialogComponent', () => {
  let component: SinergiaRestoreVersionDialogComponent;
  let fixture: ComponentFixture<SinergiaRestoreVersionDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaRestoreVersionDialogComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaRestoreVersionDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
